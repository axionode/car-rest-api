package node.axio.contracts;

import jakarta.validation.constraints.NotBlank;

public class ManufacturerUpdateRequest {
    @NotBlank(message = "Manufacturer name must not be blank")
    private String name;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
