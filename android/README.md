# Odysseus Mobile - Android App

A production-ready Android application for connecting to your Odysseus AI agent with integrated UniFi VPN support.

## Features

- **Chat Interface**: Send messages to your Odysseus agent and receive responses
- **UniFi VPN Integration**: Connect to your home network using WireGuard VPN configuration from UniFi
- **Connection Management**: Configure agent host, port, API key, and SSL settings
- **Status Monitoring**: Real-time connection status for both agent and VPN
- **Model Selection**: Choose from available models on your Odysseus instance
- **Modern UI**: Built with Jetpack Compose and Material 3 design
- **Security**: Input validation, sanitization, and secure data handling
- **Auto-Reconnect**: Automatic reconnection with exponential backoff
- **Network Monitoring**: Real-time network type and connectivity tracking

## Requirements

- Android 8.0 (API Level 26) or higher
- Odysseus AI instance running on your desktop/local network
- UniFi controller with WireGuard VPN configured (for VPN feature)
- Android Studio Hedgehog (2023.1.1) or newer
- JDK 17

## Setup

### 1. Clone and Build

```bash
cd android
./gradlew assembleDebug
```

### 2. Release Build

For production builds, first create a keystore:

```bash
keytool -genkey -v -keystore odysseus-mobile.jks -keyalg RSA -keysize 2048 -validity 10000 -alias odysseus
```

Then create `keystore.properties` (see `keystore.properties.example`):

```properties
storeFile=odysseus-mobile.jks
storePassword=your_password
keyAlias=odysseus
keyPassword=your_password
```

Build release APK:

```bash
./gradlew assembleRelease
```

### 3. Install on Device

```bash
./gradlew installDebug
```

Or install the APK from `app/build/outputs/apk/debug/app-debug.apk`

## Configuration

### Odysseus Agent Setup

1. Open the app and tap the Settings icon (top right)
2. Configure your Odysseus instance:
   - **Host**: Your Odysseus server IP address (default: 127.0.0.1 for local)
   - **Port**: Odysseus API port (default: 7000)
   - **API Key**: Optional API key if your Odysseus requires authentication
   - **Use HTTPS**: Enable if your Odysseus uses SSL
   - **Use VPN**: Enable to route agent connection through VPN

### UniFi VPN Setup

1. In your UniFi controller, navigate to Settings → VPN → WireGuard
2. Create a new WireGuard VPN server or use existing one
3. Generate a client configuration for your mobile device
4. Copy the WireGuard configuration (usually a `.conf` file)
5. In the app:
   - Go to the VPN tab
   - Tap "Configure VPN"
   - Paste your WireGuard configuration
   - Tap "Connect"

The WireGuard configuration should look like:

```ini
[Interface]
PrivateKey = YOUR_PRIVATE_KEY
Address = 10.0.0.2/24
DNS = 8.8.8.8, 8.8.4.4

[Peer]
PublicKey = SERVER_PUBLIC_KEY
Endpoint = YOUR_UNIFI_IP:51820
AllowedIPs = 0.0.0.0/0
PersistentKeepalive = 25
```

## Usage

### Chat with Odysseus

1. Ensure you're connected to your Odysseus agent (check Status tab)
2. Go to the Chat tab
3. Type your message and tap Send
4. View responses in the chat interface

### VPN Connection

1. Go to the VPN tab
2. Configure your WireGuard settings (first time only)
3. Tap "Connect" to establish VPN connection
4. The app will automatically attempt to connect to Odysseus through the VPN

### Monitor Status

1. Go to the Status tab
2. View connection status for:
   - Odysseus Agent (connected/disconnected, selected model, available models)
   - VPN (connected/disconnected, server endpoint)
3. Tap "Refresh Status" to update connection information

## Architecture

### Project Structure

```
android/
├── app/
│   ├── src/main/
│   │   ├── java/com/odysseus/mobile/
│   │   │   ├── MainActivity.kt
│   │   │   ├── data/
│   │   │   │   └── ConfigManager.kt
│   │   │   ├── network/
│   │   │   │   └── OdysseusApiClient.kt
│   │   │   ├── service/
│   │   │   │   └── VpnService.kt
│   │   │   ├── ui/
│   │   │   │   ├── screens/
│   │   │   │   │   ├── MainScreen.kt
│   │   │   │   │   └── Dialogs.kt
│   │   │   │   └── theme/
│   │   │   │       ├── Theme.kt
│   │   │   │       └── Type.kt
│   │   │   ├── viewmodel/
│   │   │   │   ├── MainViewModel.kt
│   │   │   │   └── MainViewModelFactory.kt
│   │   │   └── vpn/
│   │   │       └── WireGuardVpnManager.kt
│   │   ├── res/
│   │   └── AndroidManifest.xml
│   ├── build.gradle.kts
│   └── proguard-rules.pro
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

### Key Components

- **OdysseusApiClient**: Handles HTTP communication with Odysseus API (OpenAI-compatible endpoints)
- **WireGuardVpnManager**: Manages VPN connections using Android VpnService
- **ConfigManager**: Persists configuration using DataStore
- **MainViewModel**: Manages app state and business logic
- **MainScreen**: Compose UI with three tabs (Chat, VPN, Status)

## API Endpoints

The app communicates with Odysseus using OpenAI-compatible API endpoints:

- `GET /health` - Health check
- `GET /v1/models` - List available models
- `POST /v1/chat/completions` - Send chat messages
- `GET /v1/capabilities` - Get agent capabilities

## Security Notes

- **Local Network Only**: By default, the app connects to `127.0.0.1:7000`
- **VPN Recommended**: For remote access, use UniFi VPN to securely connect to your home network
- **API Keys**: If your Odysseus instance requires authentication, configure the API key in settings
- **SSL/TLS**: Enable HTTPS if your Odysseus instance uses SSL certificates
- **Input Validation**: All user inputs are validated and sanitized
- **Data Storage**: Configuration is stored securely using Android DataStore
- **Network Security**: The app uses cleartext traffic only when explicitly enabled in settings

## Troubleshooting

### Connection Issues

1. **Cannot connect to Odysseus**:
   - Verify Odysseus is running on your desktop
   - Check host and port settings
   - Ensure your device can reach the Odysseus server (same network or VPN)
   - Disable VPN if not needed

2. **VPN won't connect**:
   - Verify WireGuard configuration is correct
   - Check that your UniFi VPN server is running
   - Ensure the endpoint IP is accessible
   - Check that the private/public keys match

3. **API errors**:
   - Verify API key if authentication is enabled
   - Check Odysseus logs for errors
   - Ensure selected model is available

### Performance

- For best performance, use a stable network connection
- VPN connection may add latency; consider using split tunneling if supported
- Large responses may take time depending on your model and network

## Development

### Building

```bash
# Debug build
./gradlew assembleDebug

# Release build
./gradlew assembleRelease

# Clean build
./gradlew clean assembleDebug
```

### Testing

```bash
# Unit tests
./gradlew test

# Instrumented tests
./gradlew connectedAndroidTest

# Run specific test class
./gradlew test --tests InputValidatorTest
```

### Code Quality

The app includes:
- Input validation for all user inputs
- Comprehensive error handling with user-friendly messages
- Security utilities for data sanitization
- ProGuard/R8 rules for code obfuscation in release builds
- Unit tests for critical components

### Dependencies

- Jetpack Compose for UI
- OkHttp for networking
- Kotlin Coroutines for async operations
- DataStore for configuration persistence
- Material 3 for design components

## Future Enhancements

- [ ] Streaming responses support
- [ ] File upload/download
- [ ] Agent tool execution
- [ ] Push notifications for agent events
- [ ] Biometric authentication for app unlock
- [ ] Multiple agent profiles
- [ ] Voice input/output
- [ ] Background agent monitoring

## License

This project is part of the Odysseus AI ecosystem.

## Support

For issues related to:
- **Odysseus Agent**: Check [Odysseus documentation](https://odysseusai.app/)
- **UniFi VPN**: Refer to [UniFi documentation](https://ui.com/)
- **Android App**: Open an issue in the repository
