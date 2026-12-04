# Personal WireGuard VPN (Android)

A minimal Android client with Connect/Disconnect and import of a WireGuard `.conf` profile.

## Important
This app is a **VPN client**, not a VPN server or paid VPN subscription. A working WireGuard server and a valid client profile are required. The app does not create a public IP by itself.

## Build
The GitHub Actions workflow builds a debug APK automatically whenever app/build files change, and can also be started manually from **Actions → Build Android APK → Run workflow**.

After a successful run, open the workflow run and download the `PersonalWireGuardVPN-debug` artifact.

## Install and use
1. Download and install the generated APK on your Android phone.
2. Tap **Import .conf profile** and select the WireGuard configuration supplied by your VPN server.
3. Tap **Connect** and approve Android's VPN permission dialog.
4. Tap **Disconnect** to stop the tunnel.

## Security
Keep your `.conf` file private. It contains private keys and server details. Never upload it to this public repository.
