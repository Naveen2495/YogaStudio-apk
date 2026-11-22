package com.samyukthayoga.studio.data.repository

import android.app.Application
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class TrialLeadsSyncHelperTest {

    @Test
    fun parseDelimitedLeads_parsesZohoAndWebsiteCsvHeaders() {
        val csv = """
            Full Name,Phone Number,Gender,Trial Date,Preferred Slot,Experience,Health Issues,Has Yoga Mat,Booking ID,Status
            "Ananya Rao","9876501234",Female,2026-11-22,"07:00 AM - 08:00 AM",Beginner,"Back pain, Stress",Yes,SAM-401,Confirmed
            "Rohan Mehta",9988776655,Male,2026-11-23,"06:00 PM - 07:00 PM",Intermediate,"",No,SAM-402,Attended
        """.trimIndent()

        val leads = TrialLeadsSyncHelper.parseDocumentText(csv, sourceLabel = "samyukthayoga.com")

        assertThat(leads).hasSize(2)
        assertThat(leads[0].firstName).isEqualTo("Ananya")
        assertThat(leads[0].lastName).isEqualTo("Rao")
        assertThat(leads[0].mobile).isEqualTo("9876501234")
        assertThat(leads[0].trialDate).isEqualTo("2026-11-22")
        assertThat(leads[0].trialTime).isEqualTo("07:00 AM - 08:00 AM")
        assertThat(leads[0].healthCondition0).isEqualTo("Back pain, Stress")
        assertThat(leads[0].hasYogaMat).isEqualTo("Yes I have yoga mat")
        assertThat(leads[0].status).isEqualTo("Pending")
        assertThat(leads[0].bookingId).isEqualTo("SAM-401")
        assertThat(leads[0].source).isEqualTo("samyukthayoga.com")

        assertThat(leads[1].firstName).isEqualTo("Rohan")
        assertThat(leads[1].status).isEqualTo("Trial Completed")
        assertThat(leads[1].hasYogaMat).isEqualTo("No, borrow studio mat")
    }

    @Test
    fun classifyAndParse_detectsPublicHtmlBookingFormWithoutFakeLeads() {
        val html = """
            <!doctype html>
            <html>
            <head><title>Book a Free Trial - Samyuktha Yoga</title></head>
            <body>
              <iframe src="https://forms.zohopublic.in/samyukthayoga/form/BookFreeTrial/formperma/abc123"></iframe>
            </body>
            </html>
        """.trimIndent()

        val result = TrialLeadsSyncHelper.classifyAndParse(
            body = html,
            contentType = "text/html; charset=UTF-8",
            resolvedUrl = "https://samyukthayoga.com/book-a-free-trial/",
            sourceLabel = "samyukthayoga.com"
        )

        assertThat(result).isInstanceOf(RemoteLeadFetchResult.HtmlBookingPage::class.java)
        val page = result as RemoteLeadFetchResult.HtmlBookingPage
        assertThat(page.pageTitle).isEqualTo("Book a Free Trial - Samyuktha Yoga")
        assertThat(page.formProvider).isEqualTo("Zoho Forms")
        assertThat(page.embeddedFormUrl).contains("zohopublic.in")
    }

    @Test
    fun parseJsonLeads_parsesWrappedPayload() {
        val json = """
            {
              "submissions": [
                {
                  "first_name": "Kavya",
                  "last_name": "Shetty",
                  "whatsapp": "+91 9123456789",
                  "preferred_date": "2026-11-25",
                  "slot": "08:00 AM - 09:00 AM",
                  "experience": "Beginner",
                  "booking_id": "WEB-9001"
                }
              ]
            }
        """.trimIndent()

        val leads = TrialLeadsSyncHelper.parseDocumentText(json, sourceLabel = "samyukthayoga.com")

        assertThat(leads).hasSize(1)
        assertThat(leads[0].fullName).isEqualTo("Kavya Shetty")
        assertThat(leads[0].mobile).isEqualTo("+91 9123456789")
        assertThat(leads[0].trialDate).isEqualTo("2026-11-25")
        assertThat(leads[0].bookingId).isEqualTo("WEB-9001")
    }

    @Test
    fun extractFirebaseConfigFromText_extractsFromJsConfigAndRestEndpoint() {
        val bundleJs = """
            const firebaseConfig = {
              apiKey: "AIzaSyTestKey1234567890ABCDEFGH",
              authDomain: "web-trial-proj-99.firebaseapp.com",
              projectId: "web-trial-proj-99",
              appId: "1:1234567890:web:abcdef123456"
            };
            const dbId = "ai-studio-6ecf278f-6857-4b47-8777-9b7d0df5b4cb";
        """.trimIndent()

        val extractedJs = ExternalLeadsRemoteHelper.extractFirebaseConfigFromText(
            text = bundleJs,
            targetDatabaseId = "ai-studio-6ecf278f-6857-4b47-8777-9b7d0df5b4cb"
        )
        assertThat(extractedJs).isNotNull()
        assertThat(extractedJs!!.projectId).isEqualTo("web-trial-proj-99")
        assertThat(extractedJs.apiKey).isEqualTo("AIzaSyTestKey1234567890ABCDEFGH")
        assertThat(extractedJs.appId).isEqualTo("1:1234567890:web:abcdef123456")
        assertThat(extractedJs.databaseId).isEqualTo("ai-studio-6ecf278f-6857-4b47-8777-9b7d0df5b4cb")

        val restHint = """
            endpoint: "https://firestore.googleapis.com/v1/projects/my-aistudio-proj/databases/ai-studio-6ecf278f-6857-4b47-8777-9b7d0df5b4cb/documents/trial_bookings"
        """.trimIndent()
        val extractedRest = ExternalLeadsRemoteHelper.extractFirebaseConfigFromText(
            text = restHint,
            targetDatabaseId = "ai-studio-6ecf278f-6857-4b47-8777-9b7d0df5b4cb"
        )
        assertThat(extractedRest).isNotNull()
        assertThat(extractedRest!!.projectId).isEqualTo("my-aistudio-proj")
        assertThat(extractedRest.databaseId).isEqualTo("ai-studio-6ecf278f-6857-4b47-8777-9b7d0df5b4cb")
    }

    @Test
    fun parseFirestoreRestDocument_handlesNestedDataIsoTimestampsAndBooleans() {
        val restDocJson = org.json.JSONObject(
            """
            {
              "name": "projects/p/databases/db/documents/trial_bookings/booking_abc",
              "createTime": "2026-11-22T08:15:30Z",
              "fields": {
                "createdAt": { "stringValue": "2026-11-22T08:15:30Z" },
                "updatedAt": { "integerValue": "1795335330000" },
                "priority": { "stringValue": "4" },
                "data": {
                  "mapValue": {
                    "fields": {
                      "participantName": { "stringValue": "Meera Krishnan" },
                      "whatsappNumber": { "stringValue": "+91 9845011223" },
                      "appointmentDate": { "stringValue": "Fri, 27 Nov 2026" },
                      "preferredTime": { "stringValue": "06:30 AM" },
                      "matRequired": { "booleanValue": false },
                      "notes": { "stringValue": "Knee sensitivity" }
                    }
                  }
                }
              }
            }
            """.trimIndent()
        )

        val lead = ExternalLeadsRemoteHelper.parseFirestoreRestDocument(
            docObj = restDocJson,
            defaultWorkspaceId = "samyuktha_default"
        )

        assertThat(lead.id).isEqualTo("booking_abc")
        assertThat(lead.fullName).isEqualTo("Meera Krishnan")
        assertThat(lead.mobile).isEqualTo("+91 9845011223")
        assertThat(lead.trialDate).isEqualTo("2026-11-27")
        assertThat(lead.trialTime).isEqualTo("06:30 AM")
        assertThat(lead.hasYogaMat).isEqualTo("No, borrow studio mat")
        assertThat(lead.priority).isEqualTo(4)
        assertThat(lead.healthCondition0).isEqualTo("Knee sensitivity")
        assertThat(lead.createdAt).isNotNull()
        assertThat(lead.updatedAt).isNotNull()
    }

    @Test
    fun parseFlexibleDate_parsesWeekdayPrefixedAndVariousFormats() {
        assertThat(ExternalLeadsRemoteHelper.parseFlexibleDate("Fri, 22 Nov 2026").toString()).isEqualTo("2026-11-22")
        assertThat(ExternalLeadsRemoteHelper.parseFlexibleDate("2026-11-25T10:30:00Z").toString()).isEqualTo("2026-11-25")
        assertThat(ExternalLeadsRemoteHelper.parseFlexibleDate("28-Nov-2026").toString()).isEqualTo("2026-11-28")
        assertThat(ExternalLeadsRemoteHelper.parseFlexibleDate("November 30, 2026").toString()).isEqualTo("2026-11-30")
    }

    @Test
    fun parseManualProjectInput_parsesAppletConfigJsonAndEscapedBundles() {
        val appletJson = """
            {
              "projectId": "project-external-6ecf",
              "appId": "1:99887766:web:abc123def456",
              "apiKey": "AIzaSyExternalAppletKey1234567890",
              "firestoreDatabaseId": "ai-studio-6ecf278f-6857-4b47-8777-9b7d0df5b4cb"
            }
        """.trimIndent()
        val parsed = ExternalLeadsRemoteHelper.parseManualProjectInput(
            rawInput = appletJson,
            targetDatabaseId = "ai-studio-6ecf278f-6857-4b47-8777-9b7d0df5b4cb"
        )
        assertThat(parsed).isNotNull()
        assertThat(parsed!!.projectId).isEqualTo("project-external-6ecf")
        assertThat(parsed.apiKey).isEqualTo("AIzaSyExternalAppletKey1234567890")
        assertThat(parsed.appId).isEqualTo("1:99887766:web:abc123def456")
        assertThat(parsed.databaseId).isEqualTo("ai-studio-6ecf278f-6857-4b47-8777-9b7d0df5b4cb")

        val escapedBundle = """{\"projectId\":\"proj-escaped-99\",\"apiKey\":\"AIzaSyEscapedKey123456789012\"}"""
        val parsedEscaped = ExternalLeadsRemoteHelper.extractFirebaseConfigFromText(
            text = escapedBundle,
            targetDatabaseId = "ai-studio-6ecf278f-6857-4b47-8777-9b7d0df5b4cb"
        )
        assertThat(parsedEscaped?.projectId).isEqualTo("proj-escaped-99")
        assertThat(parsedEscaped?.apiKey).isEqualTo("AIzaSyEscapedKey123456789012")
    }

    @Test
    fun parseRunQueryResponse_decodesCollectionGroupSubcollectionBookings() {
        val runQueryJson = """
            [
              {
                "document": {
                  "name": "projects/p/databases/ai-studio-6ecf278f-6857-4b47-8777-9b7d0df5b4cb/documents/studios/main/trial_bookings/tb_101",
                  "createTime": "2026-11-22T09:00:00Z",
                  "fields": {
                    "fullName": { "stringValue": "Arjun Nair" },
                    "phone": { "stringValue": "9811223344" },
                    "preferredDate": { "stringValue": "2026-11-24" },
                    "slot": { "stringValue": "07:00 AM" }
                  }
                },
                "readTime": "2026-11-22T09:05:00Z"
              },
              {
                "readTime": "2026-11-22T09:05:00Z"
              }
            ]
        """.trimIndent()

        val leads = ExternalLeadsRemoteHelper.parseRunQueryResponse(runQueryJson, "samyuktha_studio_default")
        assertThat(leads).hasSize(1)
        assertThat(leads[0].id).isEqualTo("tb_101")
        assertThat(leads[0].fullName).isEqualTo("Arjun Nair")
        assertThat(leads[0].mobile).isEqualTo("9811223344")
        assertThat(leads[0].trialDate).isEqualTo("2026-11-24")
        assertThat(leads[0].trialTime).isEqualTo("07:00 AM")
    }

    @Test
    fun formatDisplayDate_and_daysUntilExpiry_supportDdMmYyyyAndLegacyIso() {
        assertThat(StudioRepository.formatDisplayDate("2026-11-22")).isEqualTo("22-11-2026")
        assertThat(StudioRepository.formatDisplayDate("22-11-2026")).isEqualTo("22-11-2026")
        assertThat(StudioRepository.formatDisplayDate("Fri, 27 Nov 2026")).isEqualTo("27-11-2026")
        assertThat(StudioRepository.formatDisplayDate("10 Sessions")).isEqualTo("10 Sessions")
        assertThat(StudioRepository.formatDisplayDate("Ongoing")).isEqualTo("Ongoing")
        assertThat(StudioRepository.formatDisplayDate("")).isEqualTo("")

        val future = java.time.LocalDate.now().plusDays(10)
        assertThat(StudioRepository.daysUntilExpiry(StudioRepository.formatDisplayDate(future))).isEqualTo(10)
        assertThat(StudioRepository.daysUntilExpiry(future.toString())).isEqualTo(10)
        assertThat(StudioRepository.daysUntilExpiry("10 Sessions")).isNull()
    }
}
