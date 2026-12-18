package nbu.uni.cscb869.winter_olympics.data.entity.Competition;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import nbu.uni.cscb869.winter_olympics.data.entity.BaseEntity;
import nbu.uni.cscb869.winter_olympics.data.entity.Gender;
import nbu.uni.cscb869.winter_olympics.data.entity.Olympic;
import nbu.uni.cscb869.winter_olympics.data.entity.Participation;

import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Entity
@Inheritance(strategy = InheritanceType.JOINED)
@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(
                value = SlalomCompetition.class,
                name = "SLALOM"
        ),
        @JsonSubTypes.Type(
                value = BiathlonCompetition.class,
                name = "BIATHLON"
        )
})
public class Competition extends BaseEntity {

    @NotBlank
    private String name;

    @Min(0)
    private int minAge;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Gender allowedGender;

    @JsonIgnore
    @OneToMany(
            mappedBy = "competition",
            fetch = FetchType.LAZY,
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<Participation> participations = new ArrayList<>();

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "olympic_id")
    private Olympic olympic;
}