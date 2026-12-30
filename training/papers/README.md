# How the model for old papers was taught

`papers.tflite` answers one question about a photo: is it a paper that was only photographed to remember it, such as a receipt, a note, a form or a whiteboard?

It is MobileNetV3 small, as Google taught it on ImageNet, with one new last layer. Only that layer was taught here.

- **Photos:** from [Open Images](https://storage.googleapis.com/openimages/web/index.html), by its labels for receipts, documents, handwriting, whiteboards, books, posters, money and others, and the ordinary photos of WAKit's list. No photo is in this repository, only its number.
- **Marks:** `marks.csv`. 1 is a paper, 0 is not. They were made by looking at each photo. Passports, identity cards and diplomas are 0 on purpose, because people need them.
- **Test:** `test.csv`, photos that it was never taught with. They were looked at while choosing how sure it has to be, so on a real phone it can be a little worse.

| How sure | Documents found, of 54 | Receipts and tickets, of 32 | Passports, cards, diplomas called a paper, of 39 | Ordinary photos called a paper, of 3,600 |
|---|---|---|---|---|
| 0.8 | 48 | 20 | 2 | 1 |
| **0.9, in the app** | **42** | **16** | **1** | **1** |
| 0.95 | 37 | 13 | 0 | 0 |

To do it again: `pip install tensorflow-cpu==2.22.1 "numpy<2.4" pillow`, then `python teach.py`. It downloads the photos, teaches, writes the model and measures it.
