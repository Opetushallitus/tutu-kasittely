export type ImiPyynto = {
  imiPyyntoNumero?: string | null;
  imiPyyntoLahetetty?: string | null;
  imiPyyntoVastattu?: string | null;
};

export type APSisalto = Partial<{
  lakiperusteToisessaJasenmaassaSaannelty?: boolean;
  lakiperustePatevyysLahtomaanOikeuksilla?: boolean;
  lakiperusteToinenEUmaaTunnustanut?: boolean;
  lakiperusteLahtomaassaSaantelematon?: boolean;
  todistusEUKansalaisuuteenRinnasteisestaAsemasta?: string;
  ammattiJohonPatevoitynyt?: string;
  ammattitoiminnanPaaAsiallinenSisalto?: string;
  koulutuksenKestoJaSisalto?: string;
  selvityksetLahtomaanViranomaiselta?: boolean;
  selvityksetLahtomaanLainsaadannosta?: boolean;
  selvityksetAikaisempiTapaus?: boolean;
  selvityksetAikaisemmanTapauksenAsiaTunnus?: string;
  selvityksetIlmeneeAsiakirjoista?: boolean;
  lisatietoja?: string;
  imiPyynto?: ImiPyynto | null;
  IMIHalytysTarkastettu?: boolean;
  muutAPPerustelut?: string;
  SEUTArviointiTehty?: boolean;
  SEUTArviointi?: string | null;
}>;
