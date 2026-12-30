"""Teaches the last layer, writes papers.tflite, and measures it. See README.md."""
import csv
import io
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from urllib.request import urlopen

import numpy as np
import tensorflow as tf
from PIL import Image
from tensorflow.python.framework.convert_to_constants import convert_variables_to_constants_v2

PHOTOS = "https://open-images-dataset.s3.amazonaws.com/"
SIDE = 224
OUT = Path("papers.tflite")


def rows(name):
    with open(name) as file:
        return list(csv.reader(file))[1:]


def photo(name):
    kept = Path("photos", name.replace("/", "_") + ".jpg")
    if not kept.exists():
        kept.parent.mkdir(exist_ok=True)
        with urlopen(PHOTOS + name + ".jpg", timeout=30) as answer:
            picture = Image.open(io.BytesIO(answer.read())).convert("RGB")
        picture.resize((256, 256), Image.BILINEAR).save(kept, quality=90)
    return np.asarray(Image.open(kept).resize((SIDE, SIDE), Image.BILINEAR), "float32")


def photos(names):
    with ThreadPoolExecutor(32) as pool:
        return np.stack(list(pool.map(photo, names)))


def seen(eye, names):
    return np.concatenate([eye.predict(photos(names[i : i + 256]), verbose=0) for i in range(0, len(names), 256)])


def teach(known, is_paper, weight):
    """One layer, by Adam, with a little pull to zero."""
    numbers, bias = np.zeros(known.shape[1]), 0.0
    first, second = np.zeros(known.shape[1] + 1), np.zeros(known.shape[1] + 1)
    for step in range(1, 1500):
        wrong = (1 / (1 + np.exp(-(known @ numbers + bias))) - is_paper) * weight / weight.sum()
        slope = np.r_[known.T @ wrong + 3e-3 * numbers, wrong.sum()]
        first, second = 0.9 * first + 0.1 * slope, 0.999 * second + 0.001 * slope**2
        move = 0.02 * (first / (1 - 0.9**step)) / (np.sqrt(second / (1 - 0.999**step)) + 1e-8)
        numbers, bias = numbers - move[:-1], bias - move[-1]
    return numbers, bias


def write(eye, numbers, bias):
    last = tf.keras.layers.Dense(1, activation="sigmoid")
    model = tf.keras.Sequential([eye, last])
    model.build((None, SIDE, SIDE, 3))
    last.set_weights([numbers[:, None].astype("float32"), np.array([bias], "float32")])
    ask = tf.function(lambda x: model(x, training=False), [tf.TensorSpec([1, SIDE, SIDE, 3], tf.float32)])
    # Without this the file is made without the numbers of the model
    whole = convert_variables_to_constants_v2(ask.get_concrete_function())
    converter = tf.lite.TFLiteConverter.from_concrete_functions([whole])
    converter.optimizations = [tf.lite.Optimize.DEFAULT]
    converter.target_spec.supported_types = [tf.float16]
    OUT.write_bytes(converter.convert())


def measure():
    model = tf.lite.Interpreter(str(OUT), num_threads=4)
    model.allocate_tensors()
    enter, leave = model.get_input_details()[0]["index"], model.get_output_details()[0]["index"]
    shares = {}
    for name, group in rows("test.csv"):
        model.set_tensor(enter, photo(name)[None])
        model.invoke()
        shares.setdefault(group, []).append(model.get_tensor(leave)[0][0])
    for sure in (0.8, 0.9, 0.95):
        print(sure, {group: f"{sum(s > sure for s in all_)} of {len(all_)}" for group, all_ in shares.items()})


def main():
    eye = tf.keras.applications.MobileNetV3Small(input_shape=(SIDE, SIDE, 3), include_top=False, pooling="avg")
    names, marks = zip(*rows("marks.csv"))
    marks = np.array(marks)
    known = seen(eye, names)
    middle, spread = known.mean(0), known.std(0) + 1e-5
    # Ordinary photos are many, so each counts less
    weight = np.select([marks == "1", marks == "0"], [2.0, 1.0], 0.3)
    numbers, bias = teach((known - middle) / spread, (marks == "1").astype(float), weight)
    write(eye, numbers / spread, bias - (numbers * middle / spread).sum())
    measure()


main()
