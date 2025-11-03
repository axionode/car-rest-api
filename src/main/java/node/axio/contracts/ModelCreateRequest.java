package node.axio.contracts;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(name = "ModelCreateRequest", description = "Payload to create a new model within a manufacturer")
public class ModelCreateRequest {

    @Schema(description = "Unique model name within the manufacturer", example = "Civic", required = true)
    @NotBlank
    private String modelName;

    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }
}
