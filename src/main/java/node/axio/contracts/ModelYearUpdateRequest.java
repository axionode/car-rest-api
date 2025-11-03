package node.axio.contracts;

import jakarta.validation.constraints.Min;
import java.util.List;

public class ModelYearUpdateRequest {

    @Min(1886)
    private int currentYear;

    @Min(1886)
    private Integer newYear;
    private List<String> categories;

    public int getCurrentYear() { return currentYear; }
    public void setCurrentYear(int currentYear) { this.currentYear = currentYear; }

    public Integer getNewYear() { return newYear; }
    public void setNewYear(Integer newYear) { this.newYear = newYear; }

    public List<String> getCategories() { return categories; }
    public void setCategories(List<String> categories) { this.categories = categories; }
}
