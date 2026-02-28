import asyncio
import logging
from bleak import BleakScanner, BleakClient

# The unique identifiers for Genesis Chat
GENESIS_SERVICE_UUID = "0000aaaa-0000-1000-8000-00805f9b34fb"
GENESIS_CHARACTERISTIC_UUID = "0000bbbb-0000-1000-8000-00805f9b34fb"
EXPECTED_GRID_KEY = "Sector7"

logging.basicConfig(level=logging.INFO, format='%(message)s')

def notification_handler(sender, data):
    logging.info(f"\n[INCOMING TRANSMISSION]: {data.decode('utf-8')}")

async def connect_and_transmit(address):
    logging.info(f"\n[~] Initiating Secure Tunnel to {address}...")
    try:
        async with BleakClient(address, timeout=10.0) as client:
            logging.info(f"[+] Tunnel Established: {client.is_connected}")
            
            # Subscribe to receive messages from Android
            await client.start_notify(GENESIS_CHARACTERISTIC_UUID, notification_handler)
            
            # Step 1: Handshake
            logging.info(f"[~] Transmitting Grid Key: {EXPECTED_GRID_KEY}...")
            auth_payload = f"AUTH:{EXPECTED_GRID_KEY}".encode('utf-8')
            await client.write_gatt_char(GENESIS_CHARACTERISTIC_UUID, auth_payload, response=True)
            logging.info("[+] Handshake payload delivered.")
            
            await asyncio.sleep(1) # Let the Android node process the auth
            
            # Step 2: Transmit Message
            message = "Priority Comms: This is a test transmission from the Laptop Node."
            logging.info(f"[~] Transmitting Message: '{message}'...")
            await client.write_gatt_char(GENESIS_CHARACTERISTIC_UUID, message.encode('utf-8'), response=True)
            logging.info("[+] Message delivered successfully.")
            
            logging.info("\n[~] Two-Way Tunnel Open. Awaiting responses from Android (Press Ctrl+C to close)...")
            while True:
                await asyncio.sleep(1)
                
    except Exception as e:
        logging.error(f"[!] Transmission failed: {e}")

async def scan_for_genesis_nodes():
    logging.info("==================================================")
    logging.info("GENESIS SYSTEMS: LAPTOP SCANNER INITIALIZED")
    logging.info("==================================================")
    logging.info(f"Scanning for Genesis Nodes (UUID: {GENESIS_SERVICE_UUID})...\n")

    while True:
        devices = await BleakScanner.discover(timeout=5.0, return_adv=True)
        found_node = None
        
        for address, (d, adv) in devices.items():
            if GENESIS_SERVICE_UUID in adv.service_uuids:
                found_node = address
                logging.info(f"[+] GENESIS NODE DETECTED!")
                logging.info(f"    Name: {d.name or adv.local_name or 'Unknown Node'}")
                logging.info(f"    MAC Address: {d.address}")
                logging.info(f"    Signal Strength (RSSI): {adv.rssi} dBm")
                logging.info("    Status: Target Acquired\n")
                break # Only process one at a time for this test
                
        if found_node:
            await connect_and_transmit(found_node)
            logging.info("\nRestarting scan sequence...\n")
            await asyncio.sleep(5)
        else:
            logging.info("[-] Grid clear. Continuing scan...")
            await asyncio.sleep(2)

if __name__ == "__main__":
    try:
        asyncio.run(scan_for_genesis_nodes())
    except KeyboardInterrupt:
        logging.info("\nScanner terminated by user.")