package node.axio.contracts;

import java.util.List;

public class CarSearchItem {
    private String manufacturer;
    private String model;
    private int year;
    private List<String> categories;

    public CarSearchItem() { }
    public CarSearchItem(String manufacturer, String model, int year, List<String> categories) {
        this.manufacturer = manufacturer;
        this.model = model;
        this.year = year;
        this.categories = categories;
    }

    public String getManufacturer() { return manufacturer; }
    public void setManufacturer(String manufacturer) { this.manufacturer = manufacturer; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }
    public List<String> getCategories() { return categories; }
    public void setCategories(List<String> categories) { this.categories = categories; }
}
