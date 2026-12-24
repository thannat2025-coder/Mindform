package com.example.ai

import com.google.firebase.ai.type.Schema

object FormulationSchema {

    fun build(): Schema = Schema.obj(
        properties = mapOf(
            "focusQuestion" to Schema.string(
                description = "1-2 focused clinical questions guiding the formulation in Thai (STEP 1 output)"
            ),
            "redFlagsDetected" to Schema.array(
                items = Schema.string(),
                description = "List of urgent red flags (e.g., suicidality, self-harm, abuse, psychosis, severe school refusal) or empty array if none"
            ),
            "twoChiefAdultPerspective" to Schema.string(
                description = "Chief complaint from parent/teacher/adult perspective in Thai"
            ),
            "twoChiefChildPerspective" to Schema.string(
                description = "Chief complaint from child/adolescent perspective in Thai"
            ),
            "canaryInCoalMineNote" to Schema.string(
                description = "Hypothesis about whether the child's symptom reflects broader family/school system stress (Canary in the Coal Mine)"
            ),
            "presenting5Dim" to Schema.obj(
                properties = mapOf(
                    "cognitive" to Schema.string(),
                    "emotional" to Schema.string(),
                    "behavioral" to Schema.string(),
                    "physical" to Schema.string(),
                    "interpersonal" to Schema.string()
                )
            ),
            "person5Domains" to Schema.obj(
                properties = mapOf(
                    "selfAndEsteem" to Schema.string(),
                    "relationships" to Schema.string(),
                    "adaptingDefenses" to Schema.string(),
                    "cognitionMentalization" to Schema.string(),
                    "workAndPlay" to Schema.string()
                )
            ),
            "developmentalReview" to Schema.obj(
                properties = mapOf(
                    "prenatalAndTemperament" to Schema.string(),
                    "stage0To3Dyadic" to Schema.string(),
                    "stage3To6Triadic" to Schema.string(),
                    "stage6To12SchoolPeers" to Schema.string(),
                    "stage13To18Identity" to Schema.string(),
                    "chronologyInterpretation" to Schema.string(
                        description = "Apply Chronology Rule: early onset (0-3y) -> global vs late onset -> circumscribed"
                    )
                )
            ),
            "cabaniss6Ideas" to Schema.obj(
                properties = mapOf(
                    "traumaAndStress" to Schema.string(),
                    "earlyCogEmoDifficulties" to Schema.string(),
                    "conflictAndDefense" to Schema.string(),
                    "objectRelations" to Schema.string(),
                    "developmentOfSelf" to Schema.string(),
                    "attachmentAndMentalization" to Schema.string(),
                    "nondynamicDynamicLink" to Schema.string(
                        description = "How biological/nondynamic issues (e.g., ADHD, LD, sleep, medical) interact with psychodynamic conflicts"
                    )
                )
            ),
            "cognitiveBehavioralSocialNotes" to Schema.string(
                description = "Brief integration of Beck CBT, Behavioral ABC, Bandura Social Learning, Sullivan Interpersonal, and CPS (Greene & Ablon)"
            ),
            "dynamicChain" to Schema.obj(
                properties = mapOf(
                    "premorbidAndTriggers" to Schema.string(),
                    "centralConflictOrDeficit" to Schema.string(),
                    "signalAnxiety" to Schema.string(),
                    "defenseMechanisms" to Schema.string(),
                    "defenseCategory" to Schema.string(
                        description = "Mature / Neurotic / Immature / Narcissistic"
                    ),
                    "healthyAdjustmentPath" to Schema.string(),
                    "decompensationSymptomAndGains" to Schema.string(
                        description = "Compromise formation + Primary Gain + Secondary Gain"
                    ),
                    "dynamicCrossSectional" to Schema.string(),
                    "geneticLongitudinal" to Schema.string()
                )
            ),
            "malansTriangles" to Schema.obj(
                properties = mapOf(
                    "conflictDefense" to Schema.string(),
                    "conflictAnxiety" to Schema.string(),
                    "conflictHiddenFeeling" to Schema.string(),
                    "personPastOther" to Schema.string(),
                    "personTherapist" to Schema.string(),
                    "personCurrentParent" to Schema.string()
                )
            ),
            "psychodynamicModelsSummary" to Schema.string(
                description = "Synthesis of Ego Psychology, Object Relations, Self Psychology, and Attachment/Mentalization"
            ),
            "bps5PsMatrix" to Schema.obj(
                properties = mapOf(
                    "bioPredisposing" to Schema.string(),
                    "bioPrecipitating" to Schema.string(),
                    "bioPerpetuating" to Schema.string(),
                    "bioProtective" to Schema.string(),
                    "socialCurrentPrecipitating" to Schema.string(),
                    "socialCurrentPerpetuating" to Schema.string(),
                    "socialCurrentProtective" to Schema.string(),
                    "socialPastPredisposing" to Schema.string(),
                    "psychPredisposing" to Schema.string(),
                    "psychPrecipitating" to Schema.string(),
                    "psychPerpetuating" to Schema.string(),
                    "psychProtective" to Schema.string()
                )
            ),
            "summers4Part" to Schema.obj(
                properties = mapOf(
                    "part1SummarizingStatement" to Schema.string(),
                    "part2NondynamicFactors" to Schema.string(),
                    "part3PsychodynamicExplanation" to Schema.string(),
                    "part4PredictingResponses" to Schema.string()
                )
            ),
            "priorityTargets" to Schema.array(
                items = Schema.string(),
                description = "Top 2-3 urgent treatment targets in Thai"
            ),
            "treatmentPlan" to Schema.obj(
                properties = mapOf(
                    "biologicalPlan" to Schema.string(),
                    "psychologicalPlan" to Schema.string(),
                    "socialFamilySchoolPlan" to Schema.string(),
                    "fourPerspectivesCure" to Schema.string(),
                    "fourPerspectivesGuide" to Schema.string(),
                    "fourPerspectivesInterrupt" to Schema.string(),
                    "fourPerspectivesRescript" to Schema.string(),
                    "transferenceCountertransference" to Schema.string(),
                    "therapyInterferingBehaviors" to Schema.string(),
                    "medicationMeaningAdherence" to Schema.string(),
                    "prognosis" to Schema.string(),
                    "sharingConsultationLetter" to Schema.string(
                        description = "Draft compassionate, jargon-free consultation summary letter for school/parents in Thai"
                    ),
                    "followUpMonitoringScales" to Schema.string(
                        description = "Recommended rating scales and signs to test the working hypothesis over time"
                    )
                )
            ),
            "hypothesisConfidenceNote" to Schema.string(
                description = "Explicit note on missing information and testable alternative hypotheses"
            )
        ),
        optionalProperties = listOf(
            "canaryInCoalMineNote",
            "cognitiveBehavioralSocialNotes",
            "psychodynamicModelsSummary",
            "hypothesisConfidenceNote"
        )
    )
}
