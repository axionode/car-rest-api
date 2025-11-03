package node.axio.contracts;

import jakarta.validation.constraints.NotBlank;

public class ModelUpdateRequest {
    @NotBlank
    private String newModelName;

    public String getNewModelName() { return newModelName; }
    public void setNewModelName(String newModelName) { this.newModelName = newModelName; }
}
