// ============================================================================
//  Panda Fit - RelojWearOsTest.kt
//  0.1.10: Pixel Watch, Galaxy Watch y demas Wear OS no se intentan conectar
//  por Bluetooth (no comparten datos); las pulseras DaFit si.
// ============================================================================
package com.pandafit.app

import com.pandafit.app.ble.BleProtocol
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RelojWearOsTest {

    @Test
    fun `reconoce relojes wear os por su nombre`() {
        assertTrue(BleProtocol.esRelojWearOs("Google Pixel Watch 2"))
        assertTrue(BleProtocol.esRelojWearOs("Galaxy Watch FE (C3D4)"))
        assertTrue(BleProtocol.esRelojWearOs("Galaxy Watch6 Classic (A1B2)"))
        assertTrue(BleProtocol.esRelojWearOs("TicWatch Pro 5"))
        assertTrue(BleProtocol.esRelojWearOs("OnePlus Watch 2"))
    }

    @Test
    fun `no confunde pulseras ni dispositivos sin nombre`() {
        assertFalse(BleProtocol.esRelojWearOs("K56 Pro"))
        assertFalse(BleProtocol.esRelojWearOs("FLS-BLE-DEV"))
        assertFalse(BleProtocol.esRelojWearOs("ANXRE"))
        assertFalse(BleProtocol.esRelojWearOs("Amazfit Bip 5"))
        assertFalse(BleProtocol.esRelojWearOs("44:1F:80:88:FE:5E"))
        assertFalse(BleProtocol.esRelojWearOs(null))
        assertFalse(BleProtocol.esRelojWearOs(""))
    }
}
