package com.example.wearable

import com.example.bluetooth.BondStatus
import com.example.bluetooth.ConnectionStatus
import com.example.bluetooth.DeviceCategory
import com.example.bluetooth.JarvisBluetoothDevice
import com.example.bluetooth.TransportType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WearableHubParserTest {

    @Test
    fun parseHeartRate_uint8AndUint16_decodesAccurately() {
        // 8-bit format (flags = 0x00), BPM = 76
        assertEquals(76, BleGattWearableParser.parseHeartRateBpm(byteArrayOf(0x00, 76)))

        // 16-bit format (flags = 0x01), BPM = 142 (0x8E, 0x00)
        assertEquals(142, BleGattWearableParser.parseHeartRateBpm(byteArrayOf(0x01, 0x8E.toByte(), 0x00)))

        // Invalid short buffer
        assertNull(BleGattWearableParser.parseHeartRateBpm(byteArrayOf(0x00)))
    }

    @Test
    fun parseBatteryPercent_clampsToRange() {
        assertEquals(84, BleGattWearableParser.parseBatteryPercent(byteArrayOf(84)))
        assertEquals(100, BleGattWearableParser.parseBatteryPercent(byteArrayOf(120)))
        assertNull(BleGattWearableParser.parseBatteryPercent(byteArrayOf()))
    }

    @Test
    fun parseSpo2Percent_decodesSfloatProperly() {
        // SFLOAT 98 with exponent 0 -> 0x0062 (little endian: 0x62, 0x00)
        assertEquals(98, BleGattWearableParser.parseSpo2Percent(byteArrayOf(0x00, 0x62, 0x00)))
    }

    @Test
    fun inferBrandAndProtocol_identifiesMultiBrandWearables() {
        val honor = JarvisBluetoothDevice(
            address = "AA:BB:CC:DD:EE:01",
            name = "HONOR Band 9",
            transportType = TransportType.BLE,
            category = DeviceCategory.WEARABLE,
            bondStatus = BondStatus.BONDED,
            connectionStatus = ConnectionStatus.CONNECTED
        )
        val uiHonor = BleGattWearableParser.inferBrandAndProtocol(honor)
        assertTrue(uiHonor.isLikelyWearable)
        assertEquals("HONOR / Huawei Health", uiHonor.brandHint)

        val xiaomi = JarvisBluetoothDevice(
            address = "AA:BB:CC:DD:EE:02",
            name = "Xiaomi Smart Band 9",
            transportType = TransportType.BLE
        )
        val uiXiaomi = BleGattWearableParser.inferBrandAndProtocol(xiaomi)
        assertTrue(uiXiaomi.isLikelyWearable)
        assertEquals("Xiaomi / Mi Fitness", uiXiaomi.brandHint)

        val speaker = JarvisBluetoothDevice(
            address = "AA:BB:CC:DD:EE:03",
            name = "Living Room Speaker",
            category = DeviceCategory.AUDIO,
            transportType = TransportType.CLASSIC
        )
        assertFalse(BleGattWearableParser.inferBrandAndProtocol(speaker).isLikelyWearable)
    }

    @Test
    fun watchFacePreset_fallsBackSafely() {
        assertEquals(WatchFacePreset.CYBER_TELEMETRY_CYAN, WatchFacePreset.fromId("cyber_cyan"))
        assertEquals(WatchFacePreset.ARC_REACTOR_GOLD, WatchFacePreset.fromId("unknown_id"))
    }
}
