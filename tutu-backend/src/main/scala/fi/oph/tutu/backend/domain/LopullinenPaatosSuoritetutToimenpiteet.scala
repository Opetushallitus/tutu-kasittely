package fi.oph.tutu.backend.domain

import java.time.LocalDateTime
import java.util.UUID

case class LopullinenPaatosSuoritetutToimenpiteet(
  hakemusId: Option[UUID] = None,
  id: Option[UUID] = None,
  sopeutumisaika: Option[SuoritetutToimenpiteetSopeutumisaika] = None,
  kelpoisuuskoe: Option[SuoritetutToimenpiteetKelpoisuuskoe] = None,
  taydentavatOpinnot: Option[SuoritetutToimenpiteetTaydentavatOpinnot] = None,
  luotu: Option[LocalDateTime] = None,
  luoja: Option[String] = None,
  muokattu: Option[LocalDateTime] = None,
  muokkaaja: Option[String] = None
)

case class SuoritetutToimenpiteetSopeutumisaika(
  tehtavat: Seq[String] = Seq.empty,
  ajanjaksot: Seq[String] = Seq.empty,
  tyonantaja: Option[String] = None,
  tyonantajaYhteystiedot: Option[String] = None,
  valvoja: Option[String] = None,
  todistusPvm: Option[String] = None
)

case class SuoritetutToimenpiteetKelpoisuuskoe(
  jarjestaja: Option[String] = None,
  todistusPvm: Option[String] = None
)

case class SuoritetutToimenpiteetTaydentavatOpinnot(
  jarjestaja: Option[String] = None,
  todistusPvm: Option[String] = None
)
