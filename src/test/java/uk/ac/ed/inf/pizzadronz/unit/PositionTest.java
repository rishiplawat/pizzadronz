package uk.ac.ed.inf.pizzadronz.unit;

import org.junit.jupiter.api.Test;
import uk.ac.ed.inf.pizzadronz.data.LngLat;
import uk.ac.ed.inf.pizzadronz.data.Position;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the Position class.
 */
class PositionTest {

    /**
     * Tests that a valid Position object is created successfully with a valid start point and angle.
     */
    @Test
    void testValidPosition() {
        LngLat start = new LngLat(-3.192473, 55.946233);
        double angle = 90.0;

        Position position = new Position(start, angle);

        assertNotNull(position, "Position should be created successfully");
        assertEquals(start, position.start(), "Start point should match the provided LngLat");
        assertEquals(angle, position.angle(), "Angle should match the provided value");
    }

    /**
     * Tests that creating a Position object with an angle below 0 throws an IllegalArgumentException.
     */
    @Test
    void testInvalidAngleBelowRange() {
        LngLat start = new LngLat(-3.192473, 55.946233);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new Position(start, -10.0),
                "Expected IllegalArgumentException for angle below 0"
        );

        assertEquals("Angle must be between 0 and 360 degrees", exception.getMessage());
    }

    /**
     * Tests that creating a Position object with an angle above 360 throws an IllegalArgumentException.
     */
    @Test
    void testInvalidAngleAboveRange() {
        LngLat start = new LngLat(-3.192473, 55.946233);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new Position(start, 400.0),
                "Expected IllegalArgumentException for angle above 360"
        );

        assertEquals("Angle must be between 0 and 360 degrees", exception.getMessage());
    }

    /**
     * Tests that boundary angles (0 and 360 degrees) are considered valid for creating a Position object.
     */
    @Test
    void testBoundaryAngles() {
        LngLat start = new LngLat(-3.192473, 55.946233);

        assertDoesNotThrow(() -> new Position(start, 0.0), "Angle at 0 degrees should be valid");
        assertDoesNotThrow(() -> new Position(start, 360.0), "Angle at 360 degrees should be valid");
    }
}
