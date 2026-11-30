package fi.oph.tutu.backend.service.generator

import java.time.format.DateTimeFormatter
import java.time.{LocalDateTime, ZoneId, ZoneOffset}

def toKyllaEi(value: Boolean): String = {
  if (value) { "Kyllä" }
  else { "Ei" }
}

def formatDate(date: LocalDateTime): String = {
  date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
}

def formatDateInSuomiZone(date: LocalDateTime): String = {
  date
    .atOffset(ZoneOffset.UTC)
    .atZoneSameInstant(ZoneId.of("Europe/Helsinki"))
    .format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
}
