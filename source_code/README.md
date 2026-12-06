# Agriculture Drone

An educational agriculture-drone project combining plant image classification,
GPS location reporting, and medicine recommendation requests.

## Project folders

- `python/` — trains and runs a TensorFlow image classifier.
- `android/` — Android Java application for GPS and medicine API requests.
- `server/` — small Java TCP receiver that logs GPS coordinates.

## 1. Train the image classifier

Install dependencies:

```bash
cd python
python -m venv .venv
# Windows: .venv\Scripts\activate
# Linux/macOS: source .venv/bin/activate
pip install -r requirements.txt
```

Arrange your image dataset:

```text
python/
└── dataset/
    ├── train/
    │   ├── healthy/
    │   └── diseased/
    └── valid/
        ├── healthy/
        └── diseased/
```

Train:

```bash
python train.py
```

Predict an image:

```bash
python predict.py path/to/plant-image.jpg
```

The model and class names are saved under `python/models/`.

## 2. Android application

Open the `android` folder inside an Android Studio project or copy the source
into an Android Studio app module.

The sample `MainActivity` expects these layout IDs:
`statusText`, `locationText`, `resultText`, `locationButton`, `medicineButton`.

Add AndroidX AppCompat dependencies in Gradle. Update `API_BASE_URL` in
`MainActivity.java` to the IP address and port of your backend server.

The app sends:
- `POST /location` with `latitude` and `longitude`
- `POST /get_medicine` with `type`

The backend must implement these endpoints and return a successful HTTP response.
The medicine endpoint in the textbook is represented here as a JSON HTTP request;
the server-side implementation/API format was not included in the supplied pages.

## 3. Java TCP location receiver

Compile and run from the project root:

```bash
javac server/src/LocationReceiver.java
java -cp server/src server.src.LocationReceiver
```

It listens on TCP port `9091` and appends received coordinate lines to
`Location.txt`.

This TCP receiver is a standalone example. The Android sample uses HTTP for its
API calls; connect it to the TCP receiver only if you deliberately change the
Android networking code to use a TCP socket.

## Hardware note

The source pages mention an agriculture drone and GPS location tracking. Actual
flight control, motor/ESC control, GPS flight navigation, and drone safety
functions are not implemented in this software starter project.
