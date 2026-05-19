Expo app scaffold for testing API compatibility.

Usage:

1. Install Expo CLI (if not installed):

```bash
npm install -g expo-cli
```

2. From `expo-app` folder install dependencies:

```bash
cd expo-app
npm install
```

3. Start the app:

```bash
npm start
```

Notes:

- The app fetches `http://127.0.0.1:8000/api/v1/mobile/hospitals` by default. If your backend runs on a different host/port (e.g., 8001), update `App.js` accordingly.
