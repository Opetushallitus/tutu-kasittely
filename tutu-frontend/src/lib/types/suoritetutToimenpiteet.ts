export type SuoritetutToimenpiteetSopeutumisaika = {
  tehtavat: string[];
  ajanjaksot: string[];
  tyonantaja?: string | null;
  tyonantajaYhteystiedot?: string | null;
  valvoja?: string | null;
  todistusPvm?: string | null;
};

export type SuoritetutToimenpiteetKelpoisuuskoe = {
  jarjestaja?: string | null;
  todistusPvm?: string | null;
};

export type SuoritetutToimenpiteetTaydentavatOpinnot = {
  jarjestaja?: string | null;
  todistusPvm?: string | null;
};

export type SuoritetutToimenpiteet = {
  id?: string;
  hakemusId?: string;
  sopeutumisaika?: SuoritetutToimenpiteetSopeutumisaika | null;
  kelpoisuuskoe?: SuoritetutToimenpiteetKelpoisuuskoe | null;
  taydentavatOpinnot?: SuoritetutToimenpiteetTaydentavatOpinnot | null;
  luoja?: string;
  luotu?: string;
  muokkaaja?: string;
  muokattu?: string;
};
