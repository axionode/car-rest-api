package node.axio.contracts;

import jakarta.validation.constraints.Min;
import java.util.List;

public class ModelYearCreateRequest {
    @Min(1886)
    private int year;
    private List<String> categories;

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }
    public List<String> getCategories() { return categories; }
    public void setCategories(List<String> categories) { this.categories = categories; }
}
