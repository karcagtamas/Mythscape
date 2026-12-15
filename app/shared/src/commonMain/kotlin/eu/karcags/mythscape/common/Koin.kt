package eu.karcags.mythscape.common

import eu.karcags.mythscape.lsp.MythscapeLspClient
import eu.karcags.mythscape.network.*
import eu.karcags.mythscape.viewmodel.*
import eu.karcags.mythscape.viewmodel.calendar.AgendaViewModel
import eu.karcags.mythscape.viewmodel.calendar.CalendarViewModel
import eu.karcags.mythscape.viewmodel.calendar.MonthlyCalendarViewModel
import eu.karcags.mythscape.viewmodel.calendar.WeeklyCalendarViewModel
import eu.karcags.mythscape.viewmodel.campaign.CampaignDashboardViewModel
import eu.karcags.mythscape.viewmodel.campaign.CampaignMembersViewModel
import eu.karcags.mythscape.viewmodel.campaign.CampaignSessionsViewModel
import eu.karcags.mythscape.viewmodel.campaign.CampaignTagsViewModel
import eu.karcags.mythscape.viewmodel.campaign.CampaignWorkspaceViewModel
import eu.karcags.mythscape.viewmodel.note.NoteEditorViewModel
import eu.karcags.mythscape.viewmodel.note.NoteWorkspaceViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule = module {
    single { NetworkConfig() }
    single { SessionManager() }

    single { HttpClientFactory.create(get(), get()) }

    single { MythscapeLspClient(get()) }

    single { AuthRepository(get()) }
    single { CampaignRepository(get()) }
    single { UserRepository(get()) }
    single { SessionRepository(get()) }
    single { NoteDslRepository(get()) }
    single { NoteRepository(get()) }

    viewModelOf(::AppViewModel)
    viewModelOf(::AuthViewModel)
    viewModelOf(::WorkspaceViewModel)
    viewModelOf(::ProfileViewModel)
    viewModelOf(::CalendarViewModel)
    viewModelOf(::AgendaViewModel)
    viewModelOf(::WeeklyCalendarViewModel)
    viewModelOf(::MonthlyCalendarViewModel)
    viewModelOf(::CampaignWorkspaceViewModel)
    viewModelOf(::CampaignDashboardViewModel)
    viewModelOf(::CampaignSessionsViewModel)
    viewModelOf(::CampaignTagsViewModel)
    viewModelOf(::CampaignMembersViewModel)
    viewModelOf(::NoteWorkspaceViewModel)
    viewModelOf(::NoteEditorViewModel)
}