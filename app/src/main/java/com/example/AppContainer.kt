package com.example

import android.content.Context
import com.example.data.MailRepository
import com.example.data.local.MaildropDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.remote.NetworkModule
import com.example.domain.AppUpdateRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: MaildropDatabase = MaildropDatabase.getInstance(appContext)
    val preferencesRepository: PreferencesRepository = PreferencesRepository(appContext)
    private val mailTmApi = NetworkModule.createMailTmApi()
    private val mailGwApi = NetworkModule.createMailGwApi()
    private val meowMailApi = NetworkModule.createMeowMailApi()
    private val tempMailIoApi = NetworkModule.createTempMailIoApi()
    private val guerrillaMailApi = NetworkModule.createGuerrillaMailApi()
    private val gitHubReleaseApi = NetworkModule.createGitHubReleaseApi()
    val appUpdateRepository: AppUpdateRepository = AppUpdateRepository(gitHubReleaseApi)
    val mailRepository: MailRepository = MailRepository(
        api = mailTmApi,
        mailGwApi = mailGwApi,
        meowMailApi = meowMailApi,
        tempMailIoApi = tempMailIoApi,
        guerrillaMailApi = guerrillaMailApi,
        accountDao = database.tempAccountDao(),
        messageDao = database.emailMessageDao(),
        aliasDao = database.gmailAliasDao()
    )
}
