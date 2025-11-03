package node.axio.contracts;

import java.util.List;
import java.util.UUID;

public class ModelYearResponse {
    private UUID id;
    private UUID manufacturerId;
    private String modelName;
    private int year;
    private List<String> categories;

    public ModelYearResponse() { }
    public ModelYearResponse(UUID id, UUID manufacturerId, String modelName, int year, List<String> categories) {
        this.id = id;
        this.manufacturerId = manufacturerId;
        this.modelName = modelName;
        this.year = year;
        this.categories = categories;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getManufacturerId() { return manufacturerId; }
    public void setManufacturerId(UUID manufacturerId) { this.manufacturerId = manufacturerId; }
    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }
    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }
    public List<String> getCategories() { return categories; }
    public void setCategories(List<String> categories) { this.categories = categories; }
}
