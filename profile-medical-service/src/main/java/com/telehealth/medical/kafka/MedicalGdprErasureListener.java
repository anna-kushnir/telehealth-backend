package com.telehealth.medical.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.telehealth.medical.repository.DoctorProfileRepository;
import com.telehealth.medical.repository.MedicalConsentRepository;
import com.telehealth.medical.repository.MedicalRecordRepository;
import com.telehealth.medical.repository.PatientProfileRepository;
import kpi.kushnir.privacy.crypto.KmsClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class MedicalGdprErasureListener {

    private final DoctorProfileRepository doctorProfileRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final MedicalConsentRepository medicalConsentRepository;
    private final KmsClient kmsClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @KafkaListener(topics = "gdpr-erasure-events", groupId = "profile-medical-gdpr-group")
    @Transactional
    public void handleGdprErasure(String message) {
        try {
            JsonNode event = objectMapper.readTree(message);
            String realUserId = event.path("realUserId").asText();
            String role = event.path("role").asText();

            log.info("Received GDPR erasure event in profile-medical-service for user {} (role={})", realUserId, role);

            if ("ROLE_DOCTOR".equals(role)) {
                UUID doctorId = UUID.fromString(realUserId);
                if (doctorProfileRepository.existsById(doctorId)) {
                    doctorProfileRepository.deleteById(doctorId);
                    log.info("Deleted public DoctorProfile for doctorId={}", doctorId);
                }
            } else if ("ROLE_PATIENT".equals(role)) {
                JsonNode pseudonymsNode = event.path("pseudonyms");
                if (pseudonymsNode.isArray()) {
                    for (JsonNode pNode : pseudonymsNode) {
                        String pseudonym = pNode.asText();
                        kmsClient.revokeKey(pseudonym);
                        medicalConsentRepository.deleteByPatientPseudonym(pseudonym);
                        medicalRecordRepository.deleteByPatientPseudonym(pseudonym);
                        patientProfileRepository.deleteByPatientPseudonym(pseudonym);
                        log.info("Shredded keys and erased medical data for pseudonym={}", pseudonym);
                    }
                }
            }
        } catch (Exception e) {
            log.error("Failed to process GDPR erasure event in profile-medical-service: {}", message, e);
        }
    }
}
