package com.example.data.local

object HmsSeedData {
    val patients = listOf(
        PatientRecordEntity(
            id = "pat-101",
            mrn = "MRN-482910",
            fullName = "Elena Vance",
            age = 54,
            gender = "Female",
            bloodType = "O+",
            wardOrRoom = "Cardiology Ward 4B",
            primaryDiagnosis = "Community-Acquired Pneumonia & Controlled HTN",
            allergies = "Penicillin (Rash)",
            heartRate = 78,
            bloodPressure = "126/82",
            spo2 = 97,
            temperatureC = 37.1,
            clinicalNotes = "Responding well to targeted respiratory therapy. Follow-up chest radiograph reviewed via PACS; mild basal clearing noted.",
            lastUpdated = "Today, 08:40"
        ),
        PatientRecordEntity(
            id = "pat-102",
            mrn = "MRN-519304",
            fullName = "Marcus Thorne",
            age = 41,
            gender = "Male",
            bloodType = "A-",
            wardOrRoom = "Neurology OPD Suite 2",
            primaryDiagnosis = "Persistent Migraine w/ Visual Aura",
            allergies = "None Known (NKDA)",
            heartRate = 68,
            bloodPressure = "118/76",
            spo2 = 99,
            temperatureC = 36.6,
            clinicalNotes = "Brain MRI T2 sequence shows normal ventricular symmetry without acute mass effect. Reviewing preventive therapy.",
            lastUpdated = "Today, 09:15"
        ),
        PatientRecordEntity(
            id = "pat-103",
            mrn = "MRN-607822",
            fullName = "Priya Nair",
            age = 62,
            gender = "Female",
            bloodType = "B+",
            wardOrRoom = "Surgical Recovery 3A",
            primaryDiagnosis = "Post-Op Cholecystitis Surveillance",
            allergies = "Sulfonamides",
            heartRate = 84,
            bloodPressure = "132/84",
            spo2 = 96,
            temperatureC = 37.3,
            clinicalNotes = "Abdominal CT portal phase confirms clean biliary surgical bed without fluid collection. Ready for step-down diet.",
            lastUpdated = "Today, 10:05"
        ),
        PatientRecordEntity(
            id = "pat-104",
            mrn = "MRN-731094",
            fullName = "David Okafor",
            age = 36,
            gender = "Male",
            bloodType = "AB+",
            wardOrRoom = "Outpatient Telemetry",
            primaryDiagnosis = "Type 2 Diabetes Mellitus Follow-up",
            allergies = "Latex",
            heartRate = 72,
            bloodPressure = "122/78",
            spo2 = 98,
            temperatureC = 36.7,
            clinicalNotes = "A1C trending down from 7.8% to 6.9%. Patient reports good tolerance on current basal regimen.",
            lastUpdated = "Yesterday, 16:30"
        )
    )

    val schedules = listOf(
        DoctorScheduleEntity(
            id = "sch-01",
            patientId = "pat-101",
            patientName = "Elena Vance",
            mrn = "MRN-482910",
            timeSlot = "09:00 AM",
            department = "Pulmonology",
            visitType = "Ward Round",
            status = "In Progress",
            chiefComplaint = "Post-antibiotic respiratory assessment & CXR correlation"
        ),
        DoctorScheduleEntity(
            id = "sch-02",
            patientId = "pat-102",
            patientName = "Marcus Thorne",
            mrn = "MRN-519304",
            timeSlot = "10:15 AM",
            department = "Neurology",
            visitType = "OPD Consult",
            status = "Waiting",
            chiefComplaint = "Brain MRI T2 review for recurrent aura headaches"
        ),
        DoctorScheduleEntity(
            id = "sch-03",
            patientId = "pat-103",
            patientName = "Priya Nair",
            mrn = "MRN-607822",
            timeSlot = "11:30 AM",
            department = "General Surgery",
            visitType = "Ward Round",
            status = "Waiting",
            chiefComplaint = "Day 2 post-op abdominal CT check & analgesia step-down"
        ),
        DoctorScheduleEntity(
            id = "sch-04",
            patientId = "pat-104",
            patientName = "David Okafor",
            mrn = "MRN-731094",
            timeSlot = "02:00 PM",
            department = "Endocrinology",
            visitType = "Telehealth",
            status = "Completed",
            chiefComplaint = "Quarterly HbA1c & metabolic panel review"
        )
    )

    val prescriptions = listOf(
        PrescriptionEntity(
            id = "rx-201",
            patientId = "pat-101",
            patientName = "Elena Vance",
            mrn = "MRN-482910",
            medicationName = "Levofloxacin 500mg Tablet",
            dosage = "500 mg",
            frequency = "Once daily PO",
            duration = "5 Days",
            prescribedBy = "Resident Dr. K. Lin",
            allergyWarning = "Penicillin allergy on file — Fluoroquinolone selected safely",
            status = "Pending",
            doctorNote = "",
            createdAt = "Today, 08:50"
        ),
        PrescriptionEntity(
            id = "rx-202",
            patientId = "pat-102",
            patientName = "Marcus Thorne",
            mrn = "MRN-519304",
            medicationName = "Sumatriptan 50mg Oral",
            dosage = "50 mg",
            frequency = "PRN acute migraine onset (max 200mg/24h)",
            duration = "30 Days",
            prescribedBy = "Dr. A. Patel",
            allergyWarning = null,
            status = "Pending",
            doctorNote = "",
            createdAt = "Today, 09:20"
        ),
        PrescriptionEntity(
            id = "rx-203",
            patientId = "pat-103",
            patientName = "Priya Nair",
            mrn = "MRN-607822",
            medicationName = "Acetaminophen 650mg",
            dosage = "650 mg",
            frequency = "Every 6 hours PRN pain",
            duration = "7 Days",
            prescribedBy = "Surgical Fellow M. Diaz",
            allergyWarning = "Monitor hepatic panel post-op",
            status = "Pending",
            doctorNote = "",
            createdAt = "Today, 10:12"
        ),
        PrescriptionEntity(
            id = "rx-204",
            patientId = "pat-104",
            patientName = "David Okafor",
            mrn = "MRN-731094",
            medicationName = "Metformin ER 500mg",
            dosage = "500 mg",
            frequency = "Once daily with evening meal",
            duration = "90 Days",
            prescribedBy = "Dr. S. Reynolds",
            allergyWarning = null,
            status = "Approved",
            doctorNote = "Continue current glycemic control target",
            createdAt = "Yesterday"
        )
    )

    val appointments = listOf(
        AppointmentEntity(
            id = "apt-301",
            patientName = "Elena Vance",
            department = "Pulmonology",
            doctorName = "Dr. S. Reynolds",
            dateLabel = "Dec 12, 2026",
            timeSlot = "10:30 AM",
            visitType = "In-Person",
            reason = "Follow-up Chest X-Ray & pulmonary function check",
            status = "Confirmed"
        ),
        AppointmentEntity(
            id = "apt-302",
            patientName = "Elena Vance",
            department = "Cardiology",
            doctorName = "Dr. H. Takahashi",
            dateLabel = "Dec 18, 2026",
            timeSlot = "02:15 PM",
            visitType = "Telehealth",
            reason = "Quarterly blood pressure telemetry review",
            status = "Confirmed"
        )
    )

    val labResults = listOf(
        LabResultEntity(
            id = "lab-401",
            patientName = "Elena Vance",
            panelName = "Complete Blood Count",
            testName = "White Blood Cell (WBC)",
            measuredValue = 11.4,
            unit = "x10^9/L",
            minRef = 4.0,
            maxRef = 10.5,
            referenceRange = "4.0 - 10.5 x10^9/L",
            flag = "High",
            collectedAt = "Today, 07:15",
            clinicianComment = "Mild leukocytosis trending downward compared to admission (14.2)."
        ),
        LabResultEntity(
            id = "lab-402",
            patientName = "Elena Vance",
            panelName = "Complete Blood Count",
            testName = "Hemoglobin (Hb)",
            measuredValue = 13.6,
            unit = "g/dL",
            minRef = 12.0,
            maxRef = 15.5,
            referenceRange = "12.0 - 15.5 g/dL",
            flag = "Normal",
            collectedAt = "Today, 07:15",
            clinicianComment = "Within healthy reference range."
        ),
        LabResultEntity(
            id = "lab-403",
            patientName = "Elena Vance",
            panelName = "Metabolic Panel",
            testName = "C-Reactive Protein (CRP)",
            measuredValue = 18.2,
            unit = "mg/L",
            minRef = 0.0,
            maxRef = 5.0,
            referenceRange = "< 5.0 mg/L",
            flag = "High",
            collectedAt = "Today, 07:15",
            clinicianComment = "Inflammatory marker improving with therapy."
        ),
        LabResultEntity(
            id = "lab-404",
            patientName = "Elena Vance",
            panelName = "Metabolic Panel",
            testName = "Serum Creatinine",
            measuredValue = 0.88,
            unit = "mg/dL",
            minRef = 0.6,
            maxRef = 1.2,
            referenceRange = "0.60 - 1.20 mg/dL",
            flag = "Normal",
            collectedAt = "Today, 07:15",
            clinicianComment = "Renal clearance normal; safe for standard dosing."
        ),
        LabResultEntity(
            id = "lab-405",
            patientName = "Elena Vance",
            panelName = "Endocrine",
            testName = "HbA1c",
            measuredValue = 5.6,
            unit = "%",
            minRef = 4.0,
            maxRef = 5.7,
            referenceRange = "4.0 - 5.7 %",
            flag = "Normal",
            collectedAt = "Dec 04, 2026",
            clinicianComment = "Normoglycemic baseline."
        )
    )

    val invoices = listOf(
        BillingInvoiceEntity(
            id = "inv-501",
            invoiceNumber = "HMS-INV-2026-8841",
            patientName = "Elena Vance",
            serviceSummary = "Chest Digital Radiography + CBC & Metabolic Labs",
            itemizedDetails = "CR Chest PA 2-View ($210.00) • Complete Blood Count ($65.00) • CRP & Metabolic Panel ($115.00) • Pulmonology Consult ($160.00)",
            totalAmount = 550.00,
            insuranceCovered = 412.50,
            patientDue = 137.50,
            status = "Pending",
            dueDate = "Dec 22, 2026"
        ),
        BillingInvoiceEntity(
            id = "inv-502",
            invoiceNumber = "HMS-INV-2026-8410",
            patientName = "Elena Vance",
            serviceSummary = "Outpatient Cardiology Telemetry Follow-up",
            itemizedDetails = "Cardiology Outpatient Visit ($185.00) • 12-Lead ECG ($75.00)",
            totalAmount = 260.00,
            insuranceCovered = 208.00,
            patientDue = 52.00,
            status = "Paid",
            dueDate = "Nov 28, 2026"
        )
    )

    val radiologyStudies = listOf(
        RadiologyStudyEntity(
            id = "rad-601",
            accessionNumber = "ACC-994012",
            studyInstanceUid = "1.2.840.113619.2.55.3.604688119.868.1249218499.101",
            patientId = "pat-101",
            patientName = "Elena Vance",
            mrn = "MRN-482910",
            modality = "CR",
            bodyPart = "CHEST",
            studyTitle = "Chest Radiograph PA/Lat",
            studyDate = "2026-12-08",
            referringPhysician = "Dr. S. Reynolds",
            radiologistName = "Dr. N. Al-Mansoor, MD",
            status = "Finalized",
            findings = "Cardiac silhouette is normal in size and contour. Mediastinum is midline. Faint patchy opacity in the right lower lobe is significantly improved compared to prior study. No pleural effusion or pneumothorax.",
            impression = "1. Resolving right lower lobe airspace opacity consistent with improving pneumonia.\n2. No acute cardiopulmonary effusion or pneumothorax.",
            totalSlices = 2,
            technicalParams = "120 kVp • 2.5 mAs • SID 180cm • Matrix 2048x2048",
            drawableKey = "chest_xray"
        ),
        RadiologyStudyEntity(
            id = "rad-602",
            accessionNumber = "ACC-994038",
            studyInstanceUid = "1.2.840.113619.2.55.3.604688119.868.1249218499.204",
            patientId = "pat-102",
            patientName = "Marcus Thorne",
            mrn = "MRN-519304",
            modality = "MR",
            bodyPart = "BRAIN",
            studyTitle = "MRI Brain w/o Contrast (T2 Axial)",
            studyDate = "2026-12-08",
            referringPhysician = "Dr. A. Patel",
            radiologistName = "Dr. R. Kowalski, MD",
            status = "Finalized",
            findings = "Ventricular system and basal cisterns are symmetric and normal in caliber. Gray-white matter differentiation is preserved throughout both cerebral hemispheres. No restricted diffusion, acute hemorrhage, or midline shift.",
            impression = "1. Normal non-contrast MRI of the brain.\n2. No acute intracranial abnormality or structural etiology for migraine aura.",
            totalSlices = 24,
            technicalParams = "3.0T • T2-FSE • TE 98ms / TR 4200ms • 4.0mm Slice",
            drawableKey = "brain_mri"
        ),
        RadiologyStudyEntity(
            id = "rad-603",
            accessionNumber = "ACC-994077",
            studyInstanceUid = "1.2.840.113619.2.55.3.604688119.868.1249218499.309",
            patientId = "pat-103",
            patientName = "Priya Nair",
            mrn = "MRN-607822",
            modality = "CT",
            bodyPart = "ABDOMEN",
            studyTitle = "CT Abdomen Portal Venous Phase",
            studyDate = "2026-12-07",
            referringPhysician = "Dr. M. Diaz",
            radiologistName = "Dr. N. Al-Mansoor, MD",
            status = "Preliminary",
            findings = "Post-cholecystectomy surgical clips in gallbladder fossa without fluid collection or free intraperitoneal air. Hepatic parenchyma, spleen, pancreas, and bilateral kidneys enhance symmetrically.",
            impression = "1. Unremarkable post-cholecystectomy abdomen.\n2. No abscess, biliary leak, or acute bowel obstruction.",
            totalSlices = 64,
            technicalParams = "120 kVp • 180 mAs • 1.25mm Helical • Iodine IV Contrast",
            drawableKey = "abdomen_ct"
        )
    )
}
