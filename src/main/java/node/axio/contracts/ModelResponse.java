package node.axio.contracts;

import java.util.UUID;

public class ModelResponse {
    private UUID manufacturerId;
    private String modelName;
    private long yearsCount;
    private UUID modelId;

    public ModelResponse() {}

    public ModelResponse(UUID manufacturerId, String modelName, long yearsCount, UUID modelId) {
        this.manufacturerId = manufacturerId;
        this.modelName = modelName;
        this.yearsCount = yearsCount;
        this.modelId = modelId;
    }

    public UUID getManufacturerId() { return manufacturerId; }
    public void setManufacturerId(UUID manufacturerId) { this.manufacturerId = manufacturerId; }

    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }

    public long getYearsCount() { return yearsCount; }
    public void setYearsCount(long yearsCount) { this.yearsCount = yearsCount; }

    public UUID getModelId() { return modelId; }
    public void setModelId(UUID modelId) { this.modelId = modelId; }
}
