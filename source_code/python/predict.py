"""Classify one plant image using the trained Agriculture Drone model."""
import argparse
import json
import numpy as np
import tensorflow as tf

parser = argparse.ArgumentParser()
parser.add_argument("image", help="Path to a plant image")
args = parser.parse_args()

model = tf.keras.models.load_model("models/agriculture_drone.keras")
with open("models/class_names.json", encoding="utf-8") as f:
    class_names = json.load(f)

image = tf.keras.utils.load_img(args.image, target_size=(224, 224))
array = tf.keras.utils.img_to_array(image)
array = np.expand_dims(array, axis=0)

probabilities = model.predict(array, verbose=0)[0]
index = int(np.argmax(probabilities))
print(f"Prediction: {class_names[index]}")
print(f"Confidence: {probabilities[index] * 100:.2f}%")
