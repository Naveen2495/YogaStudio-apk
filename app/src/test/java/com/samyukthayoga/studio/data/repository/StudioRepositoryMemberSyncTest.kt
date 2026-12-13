package com.samyukthayoga.studio.data.repository

import com.google.common.truth.Truth.assertThat
import com.google.firebase.Timestamp
import com.samyukthayoga.studio.data.model.BranchEntity
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.data.model.MemberPaymentEntity
import com.samyukthayoga.studio.data.model.PackageEntity
import org.junit.Test
import java.time.Instant

class StudioRepositoryMemberSyncTest {

    @Test
    fun mapMemberFromRawMap_supportsFlatSnakeCaseNestedMapAndTimestamps() {
        val paidTs = Timestamp(Instant.parse("2026-11-10T06:30:00Z").epochSecond, 0)
        val raw = mapOf<String, Any?>(
            "member_name" to "Ananya Rao",
            "phoneNumber" to "9876543210",
            "package_name" to "Quarterly Prana",
            "joining_date" to "2026-11-01",
            "expiry_date" to "2027-01-31",
            "payment" to mapOf(
                "paid_amount" to 9500,
                "paid_on" to paidTs,
                "payment_mode" to "UPI",
                "receipt_no" to "RCPT-2026-44"
            )
        )

        val entity = StudioRepository.mapMemberFromRawMap(id = "mem_1", data = raw)

        assertThat(entity.name).isEqualTo("Ananya Rao")
        assertThat(entity.mobile).isEqualTo("9876543210")
        assertThat(entity.plan).isEqualTo("Quarterly Prana")
        assertThat(entity.startDate).isEqualTo("2026-11-01")
        assertThat(entity.expires).isEqualTo("2027-01-31")
        assertThat(entity.feesPaid).isEqualTo("9500")
        assertThat(entity.feesPaidDate).isEqualTo("10-11-2026")
        assertThat(entity.paymentMethod).isEqualTo("UPI")
        assertThat(entity.paymentNotes).isEqualTo("RCPT-2026-44")
    }

    @Test
    fun mapMemberFromRawMap_prefersNewestEmbeddedPaymentEntryOverStaleFlatFields() {
        val raw = mapOf<String, Any?>(
            "name" to "Sarah Jenkins",
            "mobile" to "9876543211",
            "plan" to "Monthly Basic",
            "feesPaid" to "2500",
            "feesPaidDate" to "2026-10-01",
            "payments" to listOf(
                mapOf(
                    "packageName" to "Monthly Basic",
                    "amount" to 2500,
                    "paymentDate" to "2026-10-01",
                    "startDate" to "2026-10-01",
                    "endDate" to "2026-10-31",
                    "paymentStatus" to "Paid"
                ),
                mapOf(
                    "packageName" to "Quarterly Immersion",
                    "amount" to 8400,
                    "paymentDate" to "2026-12-01",
                    "startDate" to "2026-12-01",
                    "endDate" to "2027-02-28",
                    "paymentMethod" to "Card",
                    "paymentStatus" to "Paid",
                    "receiptNumber" to "INV-891"
                )
            )
        )

        val entity = StudioRepository.mapMemberFromRawMap(id = "mem_sarah", data = raw)

        assertThat(entity.plan).isEqualTo("Quarterly Immersion")
        assertThat(entity.feesPaid).isEqualTo("8400")
        assertThat(entity.feesPaidDate).isEqualTo("2026-12-01")
        assertThat(entity.startDate).isEqualTo("2026-12-01")
        assertThat(entity.expires).isEqualTo("2027-02-28")
        assertThat(entity.paymentMethod).isEqualTo("Card")
        assertThat(entity.paymentNotes).isEqualTo("INV-891")
    }

    @Test
    fun mapPaymentFromRawMap_readsNestedMemberIdentityAndIgnoresUnrelated() {
        val raw = mapOf<String, Any?>(
            "member" to mapOf(
                "id" to "mem_42",
                "fullName" to "Priya Nair",
                "phone" to "+91 98450 11223"
            ),
            "fee_amount" to 4200,
            "payment_date" to "2026-12-05",
            "payment_mode" to "GPay",
            "status" to "Paid"
        )

        val payment = StudioRepository.mapPaymentFromRawMap(id = "pay_1", data = raw)

        assertThat(payment).isNotNull()
        assertThat(payment!!.memberId).isEqualTo("mem_42")
        assertThat(payment.memberName).isEqualTo("Priya Nair")
        assertThat(payment.memberMobile).isEqualTo("+91 98450 11223")
        assertThat(payment.amountPaid).isEqualTo("4200")
        assertThat(payment.paymentMethod).isEqualTo("GPay")
    }

    @Test
    fun resolveMembershipPackageSummary_prefersNewerExternalPaymentAndIgnoresVoidedPayments() {
        val member = MemberEntity(
            id = "mem_10",
            name = "Kavya Menon",
            mobile = "9876500111",
            plan = "Monthly Standard",
            startDate = "2026-10-01",
            expires = "2026-10-31",
            feesPaid = "3000",
            feesPaidDate = "2026-10-01",
            updatedAt = Timestamp(Instant.parse("2026-11-01T00:00:00Z").epochSecond, 0)
        )
        val externalPayments = listOf(
            MemberPaymentEntity(
                id = "pay_void",
                memberId = "mem_10",
                packageName = "Annual Unlimited",
                amountPaid = "24000",
                paidDate = "2026-12-09",
                paymentStatus = "Failed",
                sortEpochSeconds = Instant.parse("2026-12-09T10:00:00Z").epochSecond
            ),
            MemberPaymentEntity(
                id = "pay_valid",
                memberMobile = "+91 98765 00111",
                packageName = "Quarterly Sadhana",
                amountPaid = "7800",
                paidDate = "2026-12-02",
                startDate = "2026-12-02",
                endDate = "2027-03-02",
                paymentMethod = "UPI",
                paymentStatus = "Paid",
                receiptRef = "TXN-771",
                sortEpochSeconds = Instant.parse("2026-12-02T10:00:00Z").epochSecond
            )
        )

        val summary = StudioRepository.resolveMembershipPackageSummary(
            member = member,
            studioPayments = externalPayments,
            currencyCode = "INR"
        )

        assertThat(summary.packageName).isEqualTo("Quarterly Sadhana")
        assertThat(summary.feesPaidDisplay).isEqualTo("₹7,800")
        assertThat(summary.feesPaidDateDisplay).isEqualTo("02-12-2026")
        assertThat(summary.startDateDisplay).isEqualTo("02-12-2026")
        assertThat(summary.endDateDisplay).isEqualTo("02-03-2027")
        assertThat(summary.paymentStatusLabel).isEqualTo("Paid")
        assertThat(summary.paymentDetailsDisplay).isEqualTo("via UPI • TXN-771")
        assertThat(summary.isFromPackageRateFallback).isFalse()
    }

    @Test
    fun resolveMembershipPackageSummary_prefersNewerMemberEditOverOlderPaymentDoc() {
        val member = MemberEntity(
            id = "mem_20",
            name = "Rohan Das",
            mobile = "9876544444",
            plan = "Monthly Plus",
            startDate = "2026-12-08",
            expires = "2027-01-08",
            feesPaid = "4800",
            feesPaidDate = "2026-12-08",
            paymentMethod = "Bank Transfer",
            paymentStatus = "Paid",
            updatedAt = Timestamp(Instant.parse("2026-12-08T12:00:00Z").epochSecond, 0)
        )
        val stalePayment = listOf(
            MemberPaymentEntity(
                id = "pay_old",
                memberId = "mem_20",
                packageName = "Monthly Standard",
                amountPaid = "2800",
                paidDate = "2026-11-01",
                paymentMethod = "Cash",
                sortEpochSeconds = Instant.parse("2026-11-01T12:00:00Z").epochSecond
            )
        )

        val summary = StudioRepository.resolveMembershipPackageSummary(
            member = member,
            studioPayments = stalePayment,
            currencyCode = "USD"
        )

        assertThat(summary.packageName).isEqualTo("Monthly Plus")
        assertThat(summary.feesPaidDisplay).isEqualTo("$4,800")
        assertThat(summary.feesPaidDateDisplay).isEqualTo("08-12-2026")
        assertThat(summary.paymentDetailsDisplay).isEqualTo("via Bank Transfer")
    }

    @Test
    fun resolveMembershipPackageSummary_usesPackageRateFallbackAndNeverHardcodesFakeFee() {
        val memberWithPackage = MemberEntity(
            id = "mem_30",
            name = "Meera Iyer",
            mobile = "9876511122",
            plan = "Annual Mastery",
            startDate = "2026-06-15"
        )
        val packages = listOf(
            PackageEntity(
                id = "pkg_annual",
                name = "Annual Mastery",
                duration = "1 Year",
                price = "36000",
                discountedPrice = "32000"
            )
        )

        val withPkgSummary = StudioRepository.resolveMembershipPackageSummary(
            member = memberWithPackage,
            packages = packages,
            currencyCode = "INR"
        )

        assertThat(withPkgSummary.feesPaidDisplay).isEqualTo("₹32,000")
        assertThat(withPkgSummary.endDateDisplay).isEqualTo("15-06-2027")
        assertThat(withPkgSummary.isFromPackageRateFallback).isTrue()
        assertThat(withPkgSummary.paymentStatusLabel).isEqualTo("Package Rate")

        val completelyBlankMember = MemberEntity(id = "mem_blank", name = "New Yogi", mobile = "9999988888")
        val blankSummary = StudioRepository.resolveMembershipPackageSummary(member = completelyBlankMember)

        assertThat(blankSummary.feesPaidDisplay).isEqualTo("Not recorded")
        assertThat(blankSummary.feesPaidDateDisplay).isEqualTo("Not recorded")
        assertThat(blankSummary.feesPaidDisplay).doesNotContain("3,500")
    }

    @Test
    fun mapMemberFromRawMap_supportsStudioFeeRecordsWhilePreservingNewerPaidFees() {
        val raw = mapOf<String, Any?>(
            "name" to "govi",
            "mobile" to "8867082080",
            "plan" to "Quarterly Wellness",
            "startDate" to "10-12-2026",
            "expires" to "10-03-2027",
            "dueDate" to "12-01-2027",
            "paidFees" to "15980",
            "offerPrice" to "7990",
            "dueAmount" to "0",
            "feeRecords" to listOf(
                mapOf(
                    "id" to "f0295160-5fb7-41cd-b516-98dd14e570dd",
                    "amount" to "7990",
                    "paidDate" to "02-12-2026",
                    "method" to "UPI",
                    "note" to ""
                )
            ),
            "updatedAt" to Timestamp(Instant.parse("2026-12-10T12:02:28Z").epochSecond, 0)
        )

        val entity = StudioRepository.mapMemberFromRawMap(id = "fu3TP2YjwyDCeflKOXwg", data = raw)

        assertThat(entity.feesPaid).isEqualTo("15980")
        assertThat(entity.feesPaidDate).isEqualTo("02-12-2026")
        assertThat(entity.paymentMethod).isEqualTo("UPI")
        assertThat(entity.startDate).isEqualTo("10-12-2026")
        assertThat(entity.expires).isEqualTo("10-03-2027")
    }

    @Test
    fun mapMemberFromRawMap_mapsTrainerAssessmentFieldsAndHistorySortedNewestFirst() {
        val assessmentTs = Timestamp(Instant.parse("2026-12-09T09:00:00Z").epochSecond, 0)
        val raw = mapOf<String, Any?>(
            "name" to "Naveen",
            "mobile" to "9900112233",
            "trainerName" to "Priya Sharma",
            "assessmentDate" to assessmentTs,
            "fitnessGoals" to listOf("Improve hamstring flexibility", "Reduce lower back stiffness"),
            "trainerAssessment" to "Good breath awareness; tight hip flexors noted.",
            "fitnessActionPlan" to "Practice Surya Namaskar A x6 + 10 min Supta Padangusthasana daily.",
            "assessmentHistory" to listOf(
                mapOf(
                    "date" to "2026-11-05",
                    "trainerName" to "Anand Verma",
                    "fitnessGoals" to "Baseline posture check",
                    "trainerAssessment" to "Initial stiffness in thoracic spine",
                    "fitnessActionPlan" to "Cat-cow & Bhujangasana warmups"
                ),
                mapOf(
                    "date" to "2026-12-09",
                    "trainerName" to "Priya Sharma",
                    "fitnessGoals" to "Deepen hip opening",
                    "trainerAssessment" to "Noticeable improvement in forward fold reach",
                    "fitnessActionPlan" to "Progress to Yin hip sequence 3x/week"
                )
            )
        )

        val entity = StudioRepository.mapMemberFromRawMap(id = "TTv6iy8AJ8raM4ElNKOs", data = raw)

        assertThat(entity.trainerName).isEqualTo("Priya Sharma")
        assertThat(entity.assessmentDate).isEqualTo("09-12-2026")
        assertThat(entity.fitnessGoals).isEqualTo("Improve hamstring flexibility\nReduce lower back stiffness")
        assertThat(entity.trainerAssessment).isEqualTo("Good breath awareness; tight hip flexors noted.")
        assertThat(entity.fitnessActionPlan).isEqualTo("Practice Surya Namaskar A x6 + 10 min Supta Padangusthasana daily.")
        assertThat(entity.assessmentHistory).hasSize(2)
        assertThat(entity.assessmentHistory.first().date).isEqualTo("09-12-2026")
        assertThat(entity.assessmentHistory.first().trainerName).isEqualTo("Priya Sharma")
        assertThat(entity.assessmentHistory.last().date).isEqualTo("05-11-2026")
    }

    @Test
    fun mapMemberFromRawMap_mapsBranchAndResolvesBranchAwarePackageAndDisplayName() {
        val raw = mapOf<String, Any?>(
            "name" to "Lakshmi",
            "mobile" to "9880011223",
            "branchId" to "NALLURHALLI",
            "plan" to "Monthly Basic",
            "startDate" to "2026-12-01"
        )
        val member = StudioRepository.mapMemberFromRawMap(id = "mem_nlr", data = raw)
        assertThat(member.branchId).isEqualTo("NALLURHALLI")

        val branches = listOf(
            BranchEntity(id = "WHITEFIELD", branchId = "WHITEFIELD", code = "WFD", name = "Whitefield", primary = true),
            BranchEntity(id = "NALLURHALLI", branchId = "NALLURHALLI", code = "NLR", name = "Nallurhalli", primary = false)
        )
        assertThat(StudioRepository.resolveBranchDisplayName(member, branches)).isEqualTo("Nallurhalli")
        assertThat(
            StudioRepository.resolveBranchDisplayName(
                MemberEntity(id = "m2", branchId = "WHITEFIELD"),
                emptyList()
            )
        ).isEqualTo("Whitefield")

        val packages = listOf(
            PackageEntity(id = "pkg_wfd", branchId = "WHITEFIELD", name = "Monthly Basic", duration = "1 Month", price = "3500"),
            PackageEntity(id = "pkg_nlr", branchId = "NALLURHALLI", name = "Monthly Basic", duration = "1 Month", price = "3000")
        )
        val summary = StudioRepository.resolveMembershipPackageSummary(
            member = member,
            packages = packages,
            currencyCode = "INR"
        )
        assertThat(summary.feesPaidDisplay).isEqualTo("₹3,000")
        assertThat(summary.endDateDisplay).isEqualTo("01-01-2027")
    }
}
