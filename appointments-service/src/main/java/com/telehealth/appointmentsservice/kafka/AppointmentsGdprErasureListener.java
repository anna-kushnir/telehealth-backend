package com.telehealth.appointmentsservice.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.telehealth.appointmentsservice.model.Appointment;
import com.telehealth.appointmentsservice.model.AppointmentStatus;
import com.telehealth.appointmentsservice.model.TimeSlot;
import com.telehealth.appointmentsservice.repository.AppointmentRepository;
import com.telehealth.appointmentsservice.repository.TimeSlotRepository;
import kpi.kushnir.privacy.crypto.KmsClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class AppointmentsGdprErasureListener {

    private final AppointmentRepository appointmentRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final KmsClient kmsClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @KafkaListener(topics = "gdpr-erasure-events", groupId = "appointments-gdpr-group")
    @Transactional
    public void handleGdprErasure(String message) {
        try {
            JsonNode event = objectMapper.readTree(message);
            String realUserId = event.path("realUserId").asText();
            String role = event.path("role").asText();

            log.info("Received GDPR erasure event in appointments-service for user {} (role={})", realUserId, role);

            if ("ROLE_DOCTOR".equals(role)) {
                UUID doctorId = UUID.fromString(realUserId);

                List<Appointment> planned = appointmentRepository.findByTimeSlot_DoctorId(doctorId).stream()
                        .filter(a -> a.getStatus() == AppointmentStatus.PLANNED)
                        .peek(a -> a.setStatus(AppointmentStatus.CANCELED))
                        .toList();
                appointmentRepository.saveAll(planned);

                timeSlotRepository.deleteAllUnbookedSlotsByDoctorId(doctorId);

                log.info("Canceled {} planned appointments and removed open slots for deleted doctorId={}", planned.size(), doctorId);

            } else if ("ROLE_PATIENT".equals(role)) {
                JsonNode pseudonymsNode = event.path("pseudonyms");
                if (pseudonymsNode.isArray()) {
                    for (JsonNode pNode : pseudonymsNode) {
                        String pseudonym = pNode.asText();

                        kmsClient.revokeKey(pseudonym);

                        List<Appointment> planned = appointmentRepository.findByPatientToken(pseudonym).stream()
                                .filter(a -> a.getStatus() == AppointmentStatus.PLANNED)
                                .toList();

                        for (Appointment appt : planned) {
                            appt.setStatus(AppointmentStatus.CANCELED);
                            TimeSlot slot = appt.getTimeSlot();
                            if (slot != null) {
                                slot.setBooked(false);
                                timeSlotRepository.save(slot);
                            }
                        }
                        appointmentRepository.saveAll(planned);
                        log.info("Shredded key and canceled {} planned appointments for patient pseudonym={}", planned.size(), pseudonym);
                    }
                }
            }
        } catch (Exception e) {
            log.error("Failed to process GDPR erasure event in appointments-service: {}", message, e);
        }
    }
}
