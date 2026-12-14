package com.aminsambung.antimaling

import java.io.File
import java.util.Properties
import javax.activation.DataHandler
import javax.activation.FileDataSource
import javax.mail.Authenticator
import javax.mail.Message
import javax.mail.PasswordAuthentication
import javax.mail.Session
import javax.mail.Transport
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeBodyPart
import javax.mail.internet.MimeMessage
import javax.mail.internet.MimeMultipart

object EmailSender {

    fun kirim(
        emailPengirim: String,
        appPassword: String,
        emailTujuan: String,
        subjek: String,
        isi: String,
        lampiran: File?
    ) {
        val properti = Properties().apply {
            put("mail.smtp.auth", "true")
            put("mail.smtp.starttls.enable", "true")
            put("mail.smtp.host", "smtp.gmail.com")
            put("mail.smtp.port", "587")
        }

        val session = Session.getInstance(properti, object : Authenticator() {
            override fun getPasswordAuthentication(): PasswordAuthentication {
                return PasswordAuthentication(emailPengirim, appPassword)
            }
        })

        val pesan = MimeMessage(session)
        pesan.setFrom(InternetAddress(emailPengirim))
        pesan.setRecipients(Message.RecipientType.TO, InternetAddress.parse(emailTujuan))
        pesan.subject = subjek

        val bagianTeks = MimeBodyPart()
        bagianTeks.setText(isi)

        val multipart = MimeMultipart()
        multipart.addBodyPart(bagianTeks)

        if (lampiran != null && lampiran.exists()) {
            val bagianLampiran = MimeBodyPart()
            val sumberData = FileDataSource(lampiran)
            bagianLampiran.dataHandler = DataHandler(sumberData)
            bagianLampiran.fileName = lampiran.name
            multipart.addBodyPart(bagianLampiran)
        }

        pesan.setContent(multipart)
        Transport.send(pesan)
    }
}
