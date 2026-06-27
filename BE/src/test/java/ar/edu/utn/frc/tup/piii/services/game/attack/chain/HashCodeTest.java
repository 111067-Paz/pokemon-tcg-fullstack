package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import org.junit.jupiter.api.Test;
import java.util.UUID;

public class HashCodeTest {
    @Test
    public void testHashCodes() {
        String[] uuids = {
            "d10c010a-360e-4735-8664-d626a5789f2d",
            "00000000-0000-0000-0000-000000000000",
            "ffffffff-ffff-ffff-ffff-ffffffffffff",
            "8bc83f08-3a83-4903-827b-fb80df8e8bc8"
        };
        for (String u : uuids) {
            UUID uuid = UUID.fromString(u);
            int code = uuid.hashCode();
            System.out.println("JAVA_UUID_HASH: " + u + " -> " + code + " (long: " + (long)code + ")");
        }
    }
}
