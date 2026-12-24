package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class InputMode(val labelTh: String) {
    TEXT("พิมพ์ข้อมูล"),
    VOICE("พูดบันทึก"),
    FILE("แนบไฟล์")
}

enum class AgeBand(val labelTh: String, val developmentalStage: String) {
    EARLY_0_3("0–3 ปี", "Dyadic Stage (Trust / Attachment)"),
    PRESCHOOL_3_6("3–6 ปี", "Triadic Stage (Oedipal / Superego)"),
    SCHOOL_6_12("6–12 ปี", "Latency (ทักษะ & เพื่อน)"),
    ADOLESCENT_13_18("13–18 ปี", "Adolescence (Identity / สื่อ)")
}

data class ClinicalInputData(
    val caseCode: String = "",
    val pseudonym: String = "",
    val ageYears: String = "",
    val ageBand: AgeBand = AgeBand.SCHOOL_6_12,
    val sex: String = "",
    val caregiverComplaint: String = "",
    val childComplaint: String = "",
    val rawNarrative: String = "",
    val voiceTranscript: String = "",
    val attachmentSummary: String = "",
    val familyContext: String = "",
    val schoolContext: String = "",
    val medicalAndMedHistory: String = "",
    val developmentalNotes: String = "",
    val redFlagsNotes: String = "",
    val inputMode: InputMode = InputMode.TEXT
)

data class Problem5Dimensions(
    val cognitive: String = "",
    val emotional: String = "",
    val behavioral: String = "",
    val physical: String = "",
    val interpersonal: String = ""
)

data class Person5Domains(
    val selfAndEsteem: String = "",
    val relationships: String = "",
    val adaptingDefenses: String = "",
    val cognitionMentalization: String = "",
    val workAndPlay: String = ""
)

data class DevelopmentalReview(
    val prenatalAndTemperament: String = "",
    val stage0To3Dyadic: String = "",
    val stage3To6Triadic: String = "",
    val stage6To12SchoolPeers: String = "",
    val stage13To18Identity: String = "",
    val chronologyInterpretation: String = ""
)

data class Cabaniss6Ideas(
    val traumaAndStress: String = "",
    val earlyCogEmoDifficulties: String = "",
    val conflictAndDefense: String = "",
    val objectRelations: String = "",
    val developmentOfSelf: String = "",
    val attachmentAndMentalization: String = "",
    val nondynamicDynamicLink: String = ""
)

data class DynamicAdjustmentChain(
    val premorbidAndTriggers: String = "",
    val centralConflictOrDeficit: String = "",
    val signalAnxiety: String = "",
    val defenseMechanisms: String = "",
    val defenseCategory: String = "",
    val healthyAdjustmentPath: String = "",
    val decompensationSymptomAndGains: String = "",
    val dynamicCrossSectional: String = "",
    val geneticLongitudinal: String = ""
)

data class MalansTriangles(
    val conflictDefense: String = "",
    val conflictAnxiety: String = "",
    val conflictHiddenFeeling: String = "",
    val personPastOther: String = "",
    val personTherapist: String = "",
    val personCurrentParent: String = ""
)

data class Bps5PsMatrix7Step(
    val bioPredisposing: String = "",
    val bioPrecipitating: String = "",
    val bioPerpetuating: String = "",
    val bioProtective: String = "",
    val socialCurrentPrecipitating: String = "",
    val socialCurrentPerpetuating: String = "",
    val socialCurrentProtective: String = "",
    val socialPastPredisposing: String = "",
    val psychPredisposing: String = "",
    val psychPrecipitating: String = "",
    val psychPerpetuating: String = "",
    val psychProtective: String = ""
)

data class Summers4Part(
    val part1SummarizingStatement: String = "",
    val part2NondynamicFactors: String = "",
    val part3PsychodynamicExplanation: String = "",
    val part4PredictingResponses: String = ""
)

data class TreatmentPlanAndPrediction(
    val biologicalPlan: String = "",
    val psychologicalPlan: String = "",
    val socialFamilySchoolPlan: String = "",
    val fourPerspectivesCure: String = "",
    val fourPerspectivesGuide: String = "",
    val fourPerspectivesInterrupt: String = "",
    val fourPerspectivesRescript: String = "",
    val transferenceCountertransference: String = "",
    val therapyInterferingBehaviors: String = "",
    val medicationMeaningAdherence: String = "",
    val prognosis: String = "",
    val sharingConsultationLetter: String = "",
    val followUpMonitoringScales: String = ""
)

data class FormulationResult(
    val focusQuestion: String = "",
    val redFlagsDetected: List<String> = emptyList(),
    val twoChiefAdultPerspective: String = "",
    val twoChiefChildPerspective: String = "",
    val canaryInCoalMineNote: String = "",
    val presenting5Dim: Problem5Dimensions = Problem5Dimensions(),
    val person5Domains: Person5Domains = Person5Domains(),
    val developmentalReview: DevelopmentalReview = DevelopmentalReview(),
    val cabaniss6Ideas: Cabaniss6Ideas = Cabaniss6Ideas(),
    val cognitiveBehavioralSocialNotes: String = "",
    val dynamicChain: DynamicAdjustmentChain = DynamicAdjustmentChain(),
    val malansTriangles: MalansTriangles = MalansTriangles(),
    val psychodynamicModelsSummary: String = "",
    val bps5PsMatrix: Bps5PsMatrix7Step = Bps5PsMatrix7Step(),
    val summers4Part: Summers4Part = Summers4Part(),
    val priorityTargets: List<String> = emptyList(),
    val treatmentPlan: TreatmentPlanAndPrediction = TreatmentPlanAndPrediction(),
    val hypothesisConfidenceNote: String = "",
    val generatedByModel: String = "",
    val generatedAt: Long = System.currentTimeMillis()
)

data class FollowUpLog(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val scaleName: String = "",
    val scoreText: String = "",
    val observationNote: String = "",
    val hypothesisUpdateSummary: String = ""
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: String = "user",
    val content: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class ClinicalCasePayload(
    val input: ClinicalInputData = ClinicalInputData(),
    val formulation: FormulationResult? = null,
    val followUps: List<FollowUpLog> = emptyList(),
    val chatHistory: List<ChatMessage> = emptyList(),
    val revisionCount: Int = 0
)

data class ClinicalCaseRecord(
    val id: String,
    val caseCode: String,
    val ageBand: AgeBand,
    val createdAt: Long,
    val updatedAt: Long,
    val hasRedFlag: Boolean,
    val hasFormulation: Boolean,
    val followUpCount: Int,
    val inputMode: InputMode,
    val encryptionAlgo: String,
    val payload: ClinicalCasePayload
)

object ClinicalJsonCodec {

    fun encodePayload(payload: ClinicalCasePayload): String {
        val root = JSONObject()
        root.put("revisionCount", payload.revisionCount)
        root.put("input", encodeInput(payload.input))
        payload.formulation?.let { root.put("formulation", encodeFormulation(it)) }
        val followUpsArr = JSONArray()
        payload.followUps.forEach { f ->
            followUpsArr.put(
                JSONObject()
                    .put("id", f.id)
                    .put("timestamp", f.timestamp)
                    .put("scaleName", f.scaleName)
                    .put("scoreText", f.scoreText)
                    .put("observationNote", f.observationNote)
                    .put("hypothesisUpdateSummary", f.hypothesisUpdateSummary)
            )
        }
        root.put("followUps", followUpsArr)
        val chatArr = JSONArray()
        payload.chatHistory.forEach { c ->
            chatArr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("role", c.role)
                    .put("content", c.content)
                    .put("timestamp", c.timestamp)
            )
        }
        root.put("chatHistory", chatArr)
        return root.toString()
    }

    fun decodePayload(jsonStr: String): ClinicalCasePayload {
        val root = JSONObject(jsonStr)
        val input = root.optJSONObject("input")?.let { decodeInput(it) } ?: ClinicalInputData()
        val formulation = root.optJSONObject("formulation")?.let { decodeFormulation(it) }
        val followUps = mutableListOf<FollowUpLog>()
        root.optJSONArray("followUps")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                followUps.add(
                    FollowUpLog(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                        scaleName = o.optString("scaleName"),
                        scoreText = o.optString("scoreText"),
                        observationNote = o.optString("observationNote"),
                        hypothesisUpdateSummary = o.optString("hypothesisUpdateSummary")
                    )
                )
            }
        }
        val chatHistory = mutableListOf<ChatMessage>()
        root.optJSONArray("chatHistory")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                chatHistory.add(
                    ChatMessage(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        role = o.optString("role", "user"),
                        content = o.optString("content"),
                        timestamp = o.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
        }
        return ClinicalCasePayload(
            input = input,
            formulation = formulation,
            followUps = followUps,
            chatHistory = chatHistory,
            revisionCount = root.optInt("revisionCount", 0)
        )
    }

    private fun encodeInput(d: ClinicalInputData): JSONObject = JSONObject()
        .put("caseCode", d.caseCode)
        .put("pseudonym", d.pseudonym)
        .put("ageYears", d.ageYears)
        .put("ageBand", d.ageBand.name)
        .put("sex", d.sex)
        .put("caregiverComplaint", d.caregiverComplaint)
        .put("childComplaint", d.childComplaint)
        .put("rawNarrative", d.rawNarrative)
        .put("voiceTranscript", d.voiceTranscript)
        .put("attachmentSummary", d.attachmentSummary)
        .put("familyContext", d.familyContext)
        .put("schoolContext", d.schoolContext)
        .put("medicalAndMedHistory", d.medicalAndMedHistory)
        .put("developmentalNotes", d.developmentalNotes)
        .put("redFlagsNotes", d.redFlagsNotes)
        .put("inputMode", d.inputMode.name)

    private fun decodeInput(o: JSONObject): ClinicalInputData = ClinicalInputData(
        caseCode = o.optString("caseCode"),
        pseudonym = o.optString("pseudonym"),
        ageYears = o.optString("ageYears"),
        ageBand = runCatching { AgeBand.valueOf(o.optString("ageBand")) }.getOrDefault(AgeBand.SCHOOL_6_12),
        sex = o.optString("sex"),
        caregiverComplaint = o.optString("caregiverComplaint"),
        childComplaint = o.optString("childComplaint"),
        rawNarrative = o.optString("rawNarrative"),
        voiceTranscript = o.optString("voiceTranscript"),
        attachmentSummary = o.optString("attachmentSummary"),
        familyContext = o.optString("familyContext"),
        schoolContext = o.optString("schoolContext"),
        medicalAndMedHistory = o.optString("medicalAndMedHistory"),
        developmentalNotes = o.optString("developmentalNotes"),
        redFlagsNotes = o.optString("redFlagsNotes"),
        inputMode = runCatching { InputMode.valueOf(o.optString("inputMode")) }.getOrDefault(InputMode.TEXT)
    )

    fun encodeFormulation(f: FormulationResult): JSONObject = JSONObject()
        .put("focusQuestion", f.focusQuestion)
        .put("redFlagsDetected", JSONArray(f.redFlagsDetected))
        .put("twoChiefAdultPerspective", f.twoChiefAdultPerspective)
        .put("twoChiefChildPerspective", f.twoChiefChildPerspective)
        .put("canaryInCoalMineNote", f.canaryInCoalMineNote)
        .put(
            "presenting5Dim", JSONObject()
                .put("cognitive", f.presenting5Dim.cognitive)
                .put("emotional", f.presenting5Dim.emotional)
                .put("behavioral", f.presenting5Dim.behavioral)
                .put("physical", f.presenting5Dim.physical)
                .put("interpersonal", f.presenting5Dim.interpersonal)
        )
        .put(
            "person5Domains", JSONObject()
                .put("selfAndEsteem", f.person5Domains.selfAndEsteem)
                .put("relationships", f.person5Domains.relationships)
                .put("adaptingDefenses", f.person5Domains.adaptingDefenses)
                .put("cognitionMentalization", f.person5Domains.cognitionMentalization)
                .put("workAndPlay", f.person5Domains.workAndPlay)
        )
        .put(
            "developmentalReview", JSONObject()
                .put("prenatalAndTemperament", f.developmentalReview.prenatalAndTemperament)
                .put("stage0To3Dyadic", f.developmentalReview.stage0To3Dyadic)
                .put("stage3To6Triadic", f.developmentalReview.stage3To6Triadic)
                .put("stage6To12SchoolPeers", f.developmentalReview.stage6To12SchoolPeers)
                .put("stage13To18Identity", f.developmentalReview.stage13To18Identity)
                .put("chronologyInterpretation", f.developmentalReview.chronologyInterpretation)
        )
        .put(
            "cabaniss6Ideas", JSONObject()
                .put("traumaAndStress", f.cabaniss6Ideas.traumaAndStress)
                .put("earlyCogEmoDifficulties", f.cabaniss6Ideas.earlyCogEmoDifficulties)
                .put("conflictAndDefense", f.cabaniss6Ideas.conflictAndDefense)
                .put("objectRelations", f.cabaniss6Ideas.objectRelations)
                .put("developmentOfSelf", f.cabaniss6Ideas.developmentOfSelf)
                .put("attachmentAndMentalization", f.cabaniss6Ideas.attachmentAndMentalization)
                .put("nondynamicDynamicLink", f.cabaniss6Ideas.nondynamicDynamicLink)
        )
        .put("cognitiveBehavioralSocialNotes", f.cognitiveBehavioralSocialNotes)
        .put(
            "dynamicChain", JSONObject()
                .put("premorbidAndTriggers", f.dynamicChain.premorbidAndTriggers)
                .put("centralConflictOrDeficit", f.dynamicChain.centralConflictOrDeficit)
                .put("signalAnxiety", f.dynamicChain.signalAnxiety)
                .put("defenseMechanisms", f.dynamicChain.defenseMechanisms)
                .put("defenseCategory", f.dynamicChain.defenseCategory)
                .put("healthyAdjustmentPath", f.dynamicChain.healthyAdjustmentPath)
                .put("decompensationSymptomAndGains", f.dynamicChain.decompensationSymptomAndGains)
                .put("dynamicCrossSectional", f.dynamicChain.dynamicCrossSectional)
                .put("geneticLongitudinal", f.dynamicChain.geneticLongitudinal)
        )
        .put(
            "malansTriangles", JSONObject()
                .put("conflictDefense", f.malansTriangles.conflictDefense)
                .put("conflictAnxiety", f.malansTriangles.conflictAnxiety)
                .put("conflictHiddenFeeling", f.malansTriangles.conflictHiddenFeeling)
                .put("personPastOther", f.malansTriangles.personPastOther)
                .put("personTherapist", f.malansTriangles.personTherapist)
                .put("personCurrentParent", f.malansTriangles.personCurrentParent)
        )
        .put("psychodynamicModelsSummary", f.psychodynamicModelsSummary)
        .put(
            "bps5PsMatrix", JSONObject()
                .put("bioPredisposing", f.bps5PsMatrix.bioPredisposing)
                .put("bioPrecipitating", f.bps5PsMatrix.bioPrecipitating)
                .put("bioPerpetuating", f.bps5PsMatrix.bioPerpetuating)
                .put("bioProtective", f.bps5PsMatrix.bioProtective)
                .put("socialCurrentPrecipitating", f.bps5PsMatrix.socialCurrentPrecipitating)
                .put("socialCurrentPerpetuating", f.bps5PsMatrix.socialCurrentPerpetuating)
                .put("socialCurrentProtective", f.bps5PsMatrix.socialCurrentProtective)
                .put("socialPastPredisposing", f.bps5PsMatrix.socialPastPredisposing)
                .put("psychPredisposing", f.bps5PsMatrix.psychPredisposing)
                .put("psychPrecipitating", f.bps5PsMatrix.psychPrecipitating)
                .put("psychPerpetuating", f.bps5PsMatrix.psychPerpetuating)
                .put("psychProtective", f.bps5PsMatrix.psychProtective)
        )
        .put(
            "summers4Part", JSONObject()
                .put("part1SummarizingStatement", f.summers4Part.part1SummarizingStatement)
                .put("part2NondynamicFactors", f.summers4Part.part2NondynamicFactors)
                .put("part3PsychodynamicExplanation", f.summers4Part.part3PsychodynamicExplanation)
                .put("part4PredictingResponses", f.summers4Part.part4PredictingResponses)
        )
        .put("priorityTargets", JSONArray(f.priorityTargets))
        .put(
            "treatmentPlan", JSONObject()
                .put("biologicalPlan", f.treatmentPlan.biologicalPlan)
                .put("psychologicalPlan", f.treatmentPlan.psychologicalPlan)
                .put("socialFamilySchoolPlan", f.treatmentPlan.socialFamilySchoolPlan)
                .put("fourPerspectivesCure", f.treatmentPlan.fourPerspectivesCure)
                .put("fourPerspectivesGuide", f.treatmentPlan.fourPerspectivesGuide)
                .put("fourPerspectivesInterrupt", f.treatmentPlan.fourPerspectivesInterrupt)
                .put("fourPerspectivesRescript", f.treatmentPlan.fourPerspectivesRescript)
                .put("transferenceCountertransference", f.treatmentPlan.transferenceCountertransference)
                .put("therapyInterferingBehaviors", f.treatmentPlan.therapyInterferingBehaviors)
                .put("medicationMeaningAdherence", f.treatmentPlan.medicationMeaningAdherence)
                .put("prognosis", f.treatmentPlan.prognosis)
                .put("sharingConsultationLetter", f.treatmentPlan.sharingConsultationLetter)
                .put("followUpMonitoringScales", f.treatmentPlan.followUpMonitoringScales)
        )
        .put("hypothesisConfidenceNote", f.hypothesisConfidenceNote)
        .put("generatedByModel", f.generatedByModel)
        .put("generatedAt", f.generatedAt)

    fun decodeFormulation(o: JSONObject, fallbackModel: String = ""): FormulationResult {
        val p5 = o.optJSONObject("presenting5Dim") ?: JSONObject()
        val pd = o.optJSONObject("person5Domains") ?: JSONObject()
        val dev = o.optJSONObject("developmentalReview") ?: JSONObject()
        val cab = o.optJSONObject("cabaniss6Ideas") ?: JSONObject()
        val dc = o.optJSONObject("dynamicChain") ?: JSONObject()
        val mt = o.optJSONObject("malansTriangles") ?: JSONObject()
        val bps = o.optJSONObject("bps5PsMatrix") ?: JSONObject()
        val sum = o.optJSONObject("summers4Part") ?: JSONObject()
        val tp = o.optJSONObject("treatmentPlan") ?: JSONObject()
        return FormulationResult(
            focusQuestion = o.optString("focusQuestion"),
            redFlagsDetected = readStringArray(o.optJSONArray("redFlagsDetected")),
            twoChiefAdultPerspective = o.optString("twoChiefAdultPerspective"),
            twoChiefChildPerspective = o.optString("twoChiefChildPerspective"),
            canaryInCoalMineNote = o.optString("canaryInCoalMineNote"),
            presenting5Dim = Problem5Dimensions(
                cognitive = p5.optString("cognitive"),
                emotional = p5.optString("emotional"),
                behavioral = p5.optString("behavioral"),
                physical = p5.optString("physical"),
                interpersonal = p5.optString("interpersonal")
            ),
            person5Domains = Person5Domains(
                selfAndEsteem = pd.optString("selfAndEsteem"),
                relationships = pd.optString("relationships"),
                adaptingDefenses = pd.optString("adaptingDefenses"),
                cognitionMentalization = pd.optString("cognitionMentalization"),
                workAndPlay = pd.optString("workAndPlay")
            ),
            developmentalReview = DevelopmentalReview(
                prenatalAndTemperament = dev.optString("prenatalAndTemperament"),
                stage0To3Dyadic = dev.optString("stage0To3Dyadic"),
                stage3To6Triadic = dev.optString("stage3To6Triadic"),
                stage6To12SchoolPeers = dev.optString("stage6To12SchoolPeers"),
                stage13To18Identity = dev.optString("stage13To18Identity"),
                chronologyInterpretation = dev.optString("chronologyInterpretation")
            ),
            cabaniss6Ideas = Cabaniss6Ideas(
                traumaAndStress = cab.optString("traumaAndStress"),
                earlyCogEmoDifficulties = cab.optString("earlyCogEmoDifficulties"),
                conflictAndDefense = cab.optString("conflictAndDefense"),
                objectRelations = cab.optString("objectRelations"),
                developmentOfSelf = cab.optString("developmentOfSelf"),
                attachmentAndMentalization = cab.optString("attachmentAndMentalization"),
                nondynamicDynamicLink = cab.optString("nondynamicDynamicLink")
            ),
            cognitiveBehavioralSocialNotes = o.optString("cognitiveBehavioralSocialNotes"),
            dynamicChain = DynamicAdjustmentChain(
                premorbidAndTriggers = dc.optString("premorbidAndTriggers"),
                centralConflictOrDeficit = dc.optString("centralConflictOrDeficit"),
                signalAnxiety = dc.optString("signalAnxiety"),
                defenseMechanisms = dc.optString("defenseMechanisms"),
                defenseCategory = dc.optString("defenseCategory"),
                healthyAdjustmentPath = dc.optString("healthyAdjustmentPath"),
                decompensationSymptomAndGains = dc.optString("decompensationSymptomAndGains"),
                dynamicCrossSectional = dc.optString("dynamicCrossSectional"),
                geneticLongitudinal = dc.optString("geneticLongitudinal")
            ),
            malansTriangles = MalansTriangles(
                conflictDefense = mt.optString("conflictDefense"),
                conflictAnxiety = mt.optString("conflictAnxiety"),
                conflictHiddenFeeling = mt.optString("conflictHiddenFeeling"),
                personPastOther = mt.optString("personPastOther"),
                personTherapist = mt.optString("personTherapist"),
                personCurrentParent = mt.optString("personCurrentParent")
            ),
            psychodynamicModelsSummary = o.optString("psychodynamicModelsSummary"),
            bps5PsMatrix = Bps5PsMatrix7Step(
                bioPredisposing = bps.optString("bioPredisposing"),
                bioPrecipitating = bps.optString("bioPrecipitating"),
                bioPerpetuating = bps.optString("bioPerpetuating"),
                bioProtective = bps.optString("bioProtective"),
                socialCurrentPrecipitating = bps.optString("socialCurrentPrecipitating"),
                socialCurrentPerpetuating = bps.optString("socialCurrentPerpetuating"),
                socialCurrentProtective = bps.optString("socialCurrentProtective"),
                socialPastPredisposing = bps.optString("socialPastPredisposing"),
                psychPredisposing = bps.optString("psychPredisposing"),
                psychPrecipitating = bps.optString("psychPrecipitating"),
                psychPerpetuating = bps.optString("psychPerpetuating"),
                psychProtective = bps.optString("psychProtective")
            ),
            summers4Part = Summers4Part(
                part1SummarizingStatement = sum.optString("part1SummarizingStatement"),
                part2NondynamicFactors = sum.optString("part2NondynamicFactors"),
                part3PsychodynamicExplanation = sum.optString("part3PsychodynamicExplanation"),
                part4PredictingResponses = sum.optString("part4PredictingResponses")
            ),
            priorityTargets = readStringArray(o.optJSONArray("priorityTargets")),
            treatmentPlan = TreatmentPlanAndPrediction(
                biologicalPlan = tp.optString("biologicalPlan"),
                psychologicalPlan = tp.optString("psychologicalPlan"),
                socialFamilySchoolPlan = tp.optString("socialFamilySchoolPlan"),
                fourPerspectivesCure = tp.optString("fourPerspectivesCure"),
                fourPerspectivesGuide = tp.optString("fourPerspectivesGuide"),
                fourPerspectivesInterrupt = tp.optString("fourPerspectivesInterrupt"),
                fourPerspectivesRescript = tp.optString("fourPerspectivesRescript"),
                transferenceCountertransference = tp.optString("transferenceCountertransference"),
                therapyInterferingBehaviors = tp.optString("therapyInterferingBehaviors"),
                medicationMeaningAdherence = tp.optString("medicationMeaningAdherence"),
                prognosis = tp.optString("prognosis"),
                sharingConsultationLetter = tp.optString("sharingConsultationLetter"),
                followUpMonitoringScales = tp.optString("followUpMonitoringScales")
            ),
            hypothesisConfidenceNote = o.optString("hypothesisConfidenceNote"),
            generatedByModel = o.optString("generatedByModel", fallbackModel),
            generatedAt = o.optLong("generatedAt", System.currentTimeMillis())
        )
    }

    private fun readStringArray(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val s = arr.optString(i).trim()
            if (s.isNotEmpty()) list.add(s)
        }
        return list
    }
}
