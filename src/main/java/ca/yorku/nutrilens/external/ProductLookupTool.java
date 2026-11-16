package ca.yorku.nutrilens.external;

import ca.yorku.nutrilens.model.Product;
import java.io.IOException;

public interface ProductLookupTool {

    Product lookup(String barcode)
        throws IOException, InterruptedException;

}
