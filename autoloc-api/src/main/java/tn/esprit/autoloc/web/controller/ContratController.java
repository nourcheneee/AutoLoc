package tn.esprit.autoloc.web.controller;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.autoloc.domain.Contrat;
import tn.esprit.autoloc.service.IContratService;
import tn.esprit.autoloc.web.dto.ContratDTO;

@RestController
@RequestMapping("/contrats")
@RequiredArgsConstructor
public class ContratController {

    private final IContratService contratService;

    @GetMapping
    public List<ContratDTO> findAll() {
        return contratService.findAll().stream()
                .map(this::convertToDto)
                .toList();
    }

    @GetMapping("/{id}")
    public ContratDTO findById(@PathVariable Long id) {
        return convertToDto(contratService.findById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ContratDTO create(@Valid @RequestBody ContratDTO contratDTO) {
        Contrat contrat = convertToEntity(contratDTO);
        return convertToDto(contratService.create(contrat));
    }

    @PutMapping("/{id}")
    public ContratDTO update(@PathVariable Long id, @Valid @RequestBody ContratDTO contratDTO) {
        Contrat contrat = convertToEntity(contratDTO);
        return convertToDto(contratService.update(id, contrat));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteById(@PathVariable Long id) {
        contratService.deleteById(id);
    }

    // ---- Mappers manuels ----

    private ContratDTO convertToDto(Contrat contrat) {
        ContratDTO dto = new ContratDTO();
        dto.setIdContrat(contrat.getIdContrat());
        dto.setDateSignature(contrat.getDateSignature());
        dto.setMontantTotal(contrat.getMontantTotal());
        dto.setValide(contrat.getValide());
        return dto;
    }

    private Contrat convertToEntity(ContratDTO dto) {
        Contrat contrat = new Contrat();
        contrat.setDateSignature(dto.getDateSignature());
        contrat.setMontantTotal(dto.getMontantTotal());
        contrat.setValide(dto.getValide());
        return contrat;
    }
}