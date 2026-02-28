import asyncio
import logging
from bless import (
    BlessServer,
    BlessGATTCharacteristic,
    GATTCharacteristicProperties,
    GATTAttributePermissions
)

# The unique identifier for Genesis Chat. Only devices broadcasting this are shown on the radar.
GENESIS_SERVICE_UUID = "0000aaaa-0000-1000-8000-00805f9b34fb"
# The channel used for the password handshake and messaging
GENESIS_CHARACTERISTIC_UUID = "0000bbbb-0000-1000-8000-00805f9b34fb"

# The Grid Key required to connect to this specific laptop node
EXPECTED_GRID_KEY = "Sector7"

logging.basicConfig(level=logging.INFO)

def read_request(characteristic: BlessGATTCharacteristic, **kwargs) -> bytearray:
    logging.info(f"Reading {characteristic.uuid}")
    return characteristic.value

def write_request(characteristic: BlessGATTCharacteristic, value: Any, **kwargs):
    characteristic.value = value
    decoded_message = value.decode('utf-8')
    
    if decoded_message.startswith("AUTH:"):
        key = decoded_message.split(":")[1]
        if key == EXPECTED_GRID_KEY:
            logging.info("\n[!] GRID KEY ACCEPTED. Secure tunnel established with mobile node.\n")
            characteristic.value = b"AUTH_SUCCESS"
        else:
            logging.warning("\n[!] INVALID GRID KEY DETECTED. Connection rejected.\n")
            characteristic.value = b"AUTH_FAILED"
    else:
        logging.info(f"\n[INCOMING TRANSMISSION]: {decoded_message}\n")

async def run(loop):
    # Name broadcasted to the Android Grid
    server_name = "Genesis Command (Laptop)"
    server = BlessServer(name=server_name, loop=loop)
    
    await server.add_new_service(GENESIS_SERVICE_UUID)
    
    # Add the communication channel
    char_flags = (
        GATTCharacteristicProperties.read |
        GATTCharacteristicProperties.write |
        GATTCharacteristicProperties.notify
    )
    permissions = (
        GATTAttributePermissions.readable |
        GATTAttributePermissions.writeable
    )
    
    await server.add_new_characteristic(
        GENESIS_SERVICE_UUID,
        GENESIS_CHARACTERISTIC_UUID,
        char_flags,
        None,
        permissions,
        "Genesis Communications Protocol"
    )

    server.read_request_func = read_request
    server.write_request_func = write_request

    logging.info(f"Starting Genesis Node: {server_name}")
    await server.start()
    logging.info("Broadcasting on Genesis Frequency (UUID: aaaa)...")
    logging.info(f"Waiting for incoming connections with Grid Key: '{EXPECTED_GRID_KEY}'")
    
    # Keep the server running
    await asyncio.sleep(3600)
    logging.info("Shutting down Node.")
    await server.stop()

if __name__ == "__main__":
    loop = asyncio.get_event_loop()
    loop.run_until_complete(run(loop))
