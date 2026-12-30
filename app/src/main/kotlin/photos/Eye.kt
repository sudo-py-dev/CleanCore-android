package com.cleancore.app.photos

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.Color
import com.cleancore.app.scan.Why
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Says what is on a photo. Null is a photo to keep. */
interface Eye : AutoCloseable {
    fun look(photo: Bitmap): Look

    override fun close() = Unit
}

/** All that has to be known about one photo. [shape] is only for finding others that look like it. */
data class Look(
    val why: Why?,
    val sharpness: Float,
    val shape: Long,
)

/** Taught for WAKit. It gives three shares that add up to 1: card, screenshot, and a photo to keep. */
private const val JUNK = "junk.tflite"
private val ANSWERS = listOf(Why.CARD, Why.SCREENSHOT)

/** Taught for CleanCore, see `training/papers`. It gives one number: how sure it is that this is a paper. */
private const val PAPERS = "papers.tflite"
private const val PAPER_SURE = 0.9f

/** So sure that about 1 of 100 ordinary photos is called junk. Lower finds more, and is wrong more often. */
private const val SURE = 0.7f
private const val BLURRY = 8f
private const val BYTES = 4
private const val THREADS = 2

/** Two small models, on the phone. No photo goes anywhere. */
class PhoneEye(
    assets: AssetManager,
) : Eye {
    private val junk = Model(assets, JUNK, ANSWERS.size + 1)
    private val papers = Model(assets, PAPERS, 1)

    /** One question at a time: the buffers belong to the models, and two at once fill them twice. */
    @Synchronized
    override fun look(photo: Bitmap): Look {
        val dots = photo.dots()
        val sharpness = sharpness(dots)
        return Look(whyOf(dots, sharpness), sharpness, shape(dots))
    }

    private fun whyOf(
        dots: IntArray,
        sharpness: Float,
    ): Why? =
        junkOf(junk.ask(dots))
            ?: Why.PAPER.takeIf { papers.ask(dots).single() > PAPER_SURE }
            ?: Why.BLURRY.takeIf { sharpness < BLURRY }

    override fun close() {
        junk.close()
        papers.close()
    }
}

/** What the shares say. The last one is "a photo to keep". */
internal fun junkOf(shares: List<Float>): Why? {
    val junk = shares.dropLast(1)
    return if (1 - shares.last() > SURE) ANSWERS[junk.indexOf(junk.max())] else null
}

/** One file with numbers, and the buffers that go in and out of it. */
private class Model(
    assets: AssetManager,
    name: String,
    private val answers: Int,
) : AutoCloseable {
    private val model = Interpreter(assets.numbers(name), Interpreter.Options().setNumThreads(THREADS))
    private val question = room(LOOK_PX * LOOK_PX * 3 * BYTES)
    private val answer = room(answers * BYTES)

    fun ask(dots: IntArray): List<Float> {
        question.clear()
        dots.forEach { dot ->
            question.putFloat(Color.red(dot).toFloat())
            question.putFloat(Color.green(dot).toFloat())
            question.putFloat(Color.blue(dot).toFloat())
        }
        question.rewind()
        answer.clear()
        model.run(question, answer)
        answer.rewind()
        return List(answers) { answer.getFloat() }
    }

    override fun close() = model.close()
}

private fun room(size: Int): ByteBuffer = ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder())

private fun AssetManager.numbers(name: String): ByteBuffer {
    val bytes = open(name).use { it.readBytes() }
    return room(bytes.size).put(bytes).also { it.rewind() }
}
