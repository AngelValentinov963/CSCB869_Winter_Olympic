package nbu.uni.cscb869.winter_olympics.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CountryMedalDTO {

    private Integer rank;

    private String country;

    private int gold;

    private int silver;

    private int bronze;

    public CountryMedalDTO(String country) {
        this.country = country;
    }

    public int getTotal() {
        return gold + silver + bronze;
    }

    public void addGold() {
        gold++;
    }

    public void addSilver() {
        silver++;
    }

    public void addBronze() {
        bronze++;
    }
}