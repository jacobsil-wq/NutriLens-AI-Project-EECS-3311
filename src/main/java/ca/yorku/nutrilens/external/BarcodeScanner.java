
package ca.yorku.nutrilens.external;

import java.io.IOException;
import java.nio.file.Path;

public interface BarcodeScanner {

    String scan(Path imagePath) throws IOException;

}
