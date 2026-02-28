# Product Specification: Mesh Crisis Hub (MCH)

## 1. Executive Summary
The Mesh Crisis Hub (MCH) is a zero-infrastructure Android application designed to provide critical communication and utility services during a total telecommunications collapse. It operates entirely offline, relying on peer-to-peer (P2P) localized networking protocols (Wi-Fi Direct and Bluetooth Low Energy) to create a resilient, self-healing mesh network between civilian smartphones.

## 2. Core Modules

### 2.1 The P2P Mesh Messenger (Zero-Infrastructure)
This module ensures the dissemination of critical alerts and text-based communication without relying on centralized internet infrastructure.

*   **Protocol Hierarchy:**
    *   **Primary (High Bandwidth/Medium Range):** Wi-Fi Direct (up to ~100-200 meters in open areas). Used for transferring larger files, syncing databases, and fast communication.
    *   **Secondary (Low Bandwidth/Short Range):** Bluetooth Low Energy (BLE) (up to ~50-100 meters). Used for maintaining the mesh structure, broadcasting brief SOS signals, and discovering nearby nodes.
*   **Routing Mechanism:** Epidemic routing or similar store-and-forward mechanisms. When a user sends a message, it is broadcast to all nearby nodes. Those nodes store the message and forward it when they encounter other nodes, ensuring the message "hops" across the city over time.
*   **Security:** Asymmetric encryption (e.g., Signal Protocol or libsodium) to ensure that only the intended recipient can read direct messages, while broadcasts remain public.

### 2.2 The Offline Crisis Hub & Utility Suite
A pre-loaded repository of critical survival and emergency information that can be accessed and shared entirely offline.

*   **Pre-loaded Content:**
    *   First aid guides and medical protocols.
    *   Emergency contact registries (local hospitals, shelters).
    *   Survival manuals (water purification, urban survival).
    *   Offline vector maps (e.g., Mapsforge or Mapbox GL Native) of the immediate city/region.
*   **The "Sneakernet" Sync:** A feature allowing users to rapidly synchronize their utility databases when connected via Wi-Fi Direct. If User A has an updated medical guide or a new regional map, User B receives it automatically upon physical proximity.

## 3. Technical Stack (Proposed)

*   **Platform:** Android (Primary focus due to greater freedom in background networking APIs compared to iOS). Minimum API Level 24 (Android 7.0) to ensure wide compatibility with older devices.
*   **Language:** Kotlin.
*   **Networking:**
    *   Android Wi-Fi P2P (Wi-Fi Direct) API.
    *   Android Bluetooth Low Energy (BLE) API.
    *   Consider evaluating existing open-source libraries like **Awala** or **Nearby Connections API** (though Google Play Services dependency should be avoided if possible to ensure true off-grid functionality).
*   **Local Storage:** SQLite/Room Database for message storage and utility data.
*   **UI/UX:** Jetpack Compose, emphasizing high contrast, low battery consumption (dark mode default), and extreme ease of use under stress.

## 4. Immediate Development Phases

*   **Phase 1: Proof of Concept (P2P Discovery)**
    *   Implement device discovery via BLE and Wi-Fi Direct.
    *   Establish a successful connection between two physical devices without internet.
*   **Phase 2: Text Transmission & Routing**
    *   Implement basic text messaging between connected nodes.
    *   Develop the "store-and-forward" logic for a 3-node hop scenario.
*   **Phase 3: The Crisis Hub integration**
    *   Embed a basic offline mapping solution and static first-aid HTML/Markdown files.
    *   Implement the P2P file-sync mechanism.
*   **Phase 4: Optimization & Security**
    *   Implement encryption.
    *   Optimize battery usage (background scanning is notoriously battery-intensive).

## 5. Security & Risk Considerations
*   **Battery Drain:** P2P networking in the background consumes significant power. A primary engineering challenge will be managing the duty cycle of radio antennas.
*   **Detection:** Active Wi-Fi and Bluetooth broadcasting can be detected by adversarial forces utilizing radio direction-finding equipment. A "Stealth Mode" (receive-only or periodic micro-bursts) must be implemented.
*   **Spam/Misinformation:** Epidemic routing is susceptible to flooding. A rudimentary web-of-trust or reputation system may be required to prevent malicious actors from crippling the mesh with noise.