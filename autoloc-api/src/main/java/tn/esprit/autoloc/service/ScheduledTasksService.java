package tn.esprit.autoloc.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tn.esprit.autoloc.domain.Contrat;
import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.domain.StatutReservation;
import tn.esprit.autoloc.domain.StatutVehicule;
import tn.esprit.autoloc.domain.Vehicule;
import tn.esprit.autoloc.repository.IContratRepository;
import tn.esprit.autoloc.repository.IReservationRepository;
import tn.esprit.autoloc.repository.IVehiculeRepository;

@Service
@RequiredArgsConstructor
public class ScheduledTasksService {

    private static final Logger log = LoggerFactory.getLogger(ScheduledTasksService.class);

    private final IReservationRepository reservationRepository;
    private final IVehiculeRepository vehiculeRepository;
    private final IContratRepository contratRepository;

    /**
     * Tâche 1 : Libération automatique des véhicules en fin de location
     * Tous les jours à 00:00 (minuit)
     */
    @Scheduled(cron = "0 0 0 * * ?")
    public void libererVehiculesEnFinDeLocation() {
        log.info("[SCHEDULED] Libération des véhicules en fin de location - {}",
                LocalDateTime.now());

        List<Reservation> terminees = reservationRepository.findAll().stream()
                .filter(r -> r.getStatut() == StatutReservation.TERMINEE)
                .toList();

        int count = 0;
        for (Reservation r : terminees) {
            Vehicule v = r.getVehicule();
            if (v != null && v.getStatut() == StatutVehicule.LOUE) {
                v.setStatut(StatutVehicule.DISPONIBLE);
                vehiculeRepository.save(v);
                count++;
            }
        }

        log.info("[SCHEDULED] {} véhicule(s) libéré(s)", count);
    }

    /**
     * Tâche 2 : Alerte contrats arrivant à échéance (dans 7 jours)
     * Tous les jours à 08:00
     */
    @Scheduled(cron = "0 0 8 * * ?")
    public void alerterContratsAEcheance() {
        log.info("[SCHEDULED] Alerte contrats à échéance - {}", LocalDateTime.now());

        LocalDate dans7Jours = LocalDate.now().plusDays(7);
        List<Contrat> contrats = contratRepository.findAll().stream()
                .filter(c -> c.getDateSignature().plusMonths(1).isBefore(dans7Jours))
                .toList();

        log.info("[SCHEDULED] {} contrat(s) arrivent à échéance dans les 7 jours", contrats.size());
    }

    /**
     * Tâche 3 : Rapport statistiques hebdomadaire
     * Chaque lundi à 09:00
     */
    @Scheduled(cron = "0 0 9 ? * MON")
    public void rapportStatistiquesHebdomadaire() {
        log.info("[SCHEDULED] Rapport statistiques hebdomadaire - {}", LocalDateTime.now());

        long nbReservations = reservationRepository.count();
        long nbContrats = contratRepository.count();
        long nbVehicules = vehiculeRepository.count();

        log.info("[SCHEDULED] Stats : {} réservations, {} contrats, {} véhicules",
                nbReservations, nbContrats, nbVehicules);
    }

    /**
     * Tâche 4 : Nettoyage des réservations EN_ATTENTE expirées (> 30 jours)
     * Tous les jours à 02:00
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void nettoyerReservationsExpirees() {
        log.info("[SCHEDULED] Nettoyage réservations expirées - {}", LocalDateTime.now());

        LocalDate ilYa30Jours = LocalDate.now().minusDays(30);
        List<Reservation> expirees = reservationRepository.findAll().stream()
                .filter(r -> r.getStatut() == StatutReservation.EN_ATTENTE
                        && r.getDateDebut().isBefore(ilYa30Jours))
                .toList();

        reservationRepository.deleteAll(expirees);
        log.info("[SCHEDULED] {} réservation(s) expirée(s) supprimée(s)", expirees.size());
    }
}