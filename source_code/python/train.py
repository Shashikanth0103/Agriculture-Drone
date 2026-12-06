"""
Agriculture Drone - plant image classification training
Dataset layout:
dataset/
  train/
    healthy/
    diseased/
  valid/
    healthy/
    diseased/

The model predicts one of two image classes. Update the class folders to
match the crop/disease categories in your own dataset.
"""
from pathlib import Path
import json
import tensorflow as tf
from tensorflow.keras import layers, models
from tensorflow.keras.callbacks import EarlyStopping, ModelCheckpoint, ReduceLROnPlateau

IMAGE_SIZE = (224, 224)
BATCH_SIZE = 8
EPOCHS = 30
DATASET_DIR = Path("dataset")
MODEL_DIR = Path("models")
MODEL_DIR.mkdir(exist_ok=True)

train_dir = DATASET_DIR / "train"
valid_dir = DATASET_DIR / "valid"

if not train_dir.exists() or not valid_dir.exists():
    raise SystemExit(
        "Dataset folders not found. Create dataset/train and dataset/valid "
        "with one subfolder per class."
    )

train_ds = tf.keras.utils.image_dataset_from_directory(
    train_dir, image_size=IMAGE_SIZE, batch_size=BATCH_SIZE,
    label_mode="categorical", shuffle=True
)
valid_ds = tf.keras.utils.image_dataset_from_directory(
    valid_dir, image_size=IMAGE_SIZE, batch_size=BATCH_SIZE,
    label_mode="categorical", shuffle=False
)

class_names = train_ds.class_names
if len(class_names) != 2:
    print(f"Detected {len(class_names)} classes: {class_names}")

with open(MODEL_DIR / "class_names.json", "w", encoding="utf-8") as f:
    json.dump(class_names, f, indent=2)

AUTOTUNE = tf.data.AUTOTUNE
train_ds = train_ds.prefetch(AUTOTUNE)
valid_ds = valid_ds.prefetch(AUTOTUNE)

augmentation = tf.keras.Sequential([
    layers.RandomFlip("horizontal"),
    layers.RandomRotation(0.08),
    layers.RandomZoom(0.15),
])

model = models.Sequential([
    layers.Input(shape=(224, 224, 3)),
    augmentation,
    layers.Rescaling(1.0 / 255),
    layers.Conv2D(32, 3, padding="same", activation="relu"),
    layers.MaxPooling2D(),
    layers.BatchNormalization(),
    layers.Conv2D(64, 3, padding="same", activation="relu"),
    layers.MaxPooling2D(),
    layers.BatchNormalization(),
    layers.Conv2D(128, 3, padding="same", activation="relu"),
    layers.MaxPooling2D(),
    layers.BatchNormalization(),
    layers.Conv2D(256, 3, padding="same", activation="relu"),
    layers.MaxPooling2D(),
    layers.BatchNormalization(),
    layers.Flatten(),
    layers.Dense(256, activation="relu"),
    layers.Dropout(0.4),
    layers.Dense(len(class_names), activation="softmax"),
])

model.compile(
    optimizer="adam",
    loss="categorical_crossentropy",
    metrics=["accuracy"],
)
model.summary()

callbacks = [
    ModelCheckpoint(
        MODEL_DIR / "agriculture_drone.keras",
        monitor="val_accuracy", save_best_only=True
    ),
    EarlyStopping(monitor="val_loss", patience=6, restore_best_weights=True),
    ReduceLROnPlateau(monitor="val_loss", factor=0.5, patience=3),
]

history = model.fit(
    train_ds, validation_data=valid_ds, epochs=EPOCHS, callbacks=callbacks
)

loss, accuracy = model.evaluate(valid_ds)
print(f"Validation loss: {loss:.4f}")
print(f"Validation accuracy: {accuracy:.2%}")
model.save(MODEL_DIR / "agriculture_drone_final.keras")
