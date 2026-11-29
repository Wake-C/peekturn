package app.peekturn.reader.learning

import org.junit.Assert.assertEquals
import org.junit.Test

class FloatingLookupDockTest {
    @Test fun docksAtTheNearestEdgeWithTheWholeTouchTargetOnscreen() {
        assertEquals(0, dockX(12, 400, 54))
        assertEquals(346, dockX(340, 400, 54))
    }

    @Test fun staysAtTheSameEdgeWhenAlreadyDocked() {
        assertEquals(0, dockX(0, 400, 54))
        assertEquals(346, dockX(346, 400, 54))
    }
}
