package tn.esprit.autoloc.domain;

import jakarta.persistence.*;
import lombok.*;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.FetchType;
import java.util.Set;
import java.util.HashSet;
@Entity
@Table(name = "equipement")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Equipement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idEquipement;

    @Column(nullable = false, length = 100)
    private String libelle;
    @ManyToMany(mappedBy = "equipements", fetch = FetchType.LAZY)
    private Set<Vehicule> vehicules = new HashSet<>();
}