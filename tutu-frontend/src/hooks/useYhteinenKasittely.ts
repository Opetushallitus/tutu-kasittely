import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';

import {
  YhteinenKasittely,
  YhteinenKasittelyDTO,
} from '../lib/types/yhteinenkasittely';
import {
  YKKysymysDTO,
  YKVastausDTO,
} from '../lib/types/yhteisenKasittelynViesti';

import { SortOrder } from '@/src/app/components/types';
import {
  doApiDelete,
  doApiFetch,
  doApiPatch,
  doApiPost,
} from '@/src/lib/tutu-backend/api';

const getYhteinenKasittely = async (
  hakemusOid: string,
  sortParam: SortOrder,
): Promise<YhteinenKasittely[]> => {
  const query = `?sort=${sortParam}`;
  const yhteiskasittelyt = await doApiFetch(
    `hakemus/${hakemusOid}/yhteinenkasittely`,
    {
      queryParams: query,
    },
    'no-store',
  );
  return yhteiskasittelyt.map((ykDto: YhteinenKasittelyDTO) => ({
    aloitusViesti: ykDto.aloitusViesti,
    jatkoKasittelyt: ykDto.jatkoKasittelyt || [],
  }));
};

const postYhteinenKasittely = async (
  hakemusOid: string,
  kasittely: YKKysymysDTO,
): Promise<unknown> => {
  return doApiPost(`hakemus/${hakemusOid}/yhteinenkasittely`, kasittely);
};

const patchYhteinenKasittelyVastaus = async (
  hakemusOid: string,
  payload: YKVastausDTO,
): Promise<unknown> => {
  return doApiPost(
    `hakemus/${hakemusOid}/yhteinenkasittely/${payload.parentId}`,
    payload,
  );
};

const patchYhteinenKasittelyLuettu = async (
  hakemusOid: string,
  viestiId: string,
): Promise<unknown> => {
  return doApiPatch(
    `hakemus/${hakemusOid}/yhteinenkasittely/${viestiId}/luettu`,
    {},
  );
};
const deleteYhteinenKasittely = async (
  hakemusOid: string,
  viestiId: string,
) => {
  const url = `hakemus/${hakemusOid}/yhteinenkasittely/${viestiId}`;
  return await doApiDelete(url, undefined);
};

export const useYhteinenKasittely = (
  hakemusOid: string,
  sortParam: SortOrder,
) => {
  const queryClient = useQueryClient();
  const queryKey = ['getYhteinenKasittely', hakemusOid, sortParam];

  const query = useQuery({
    queryKey,
    queryFn: () => getYhteinenKasittely(hakemusOid, sortParam),
    enabled: !!hakemusOid,
    throwOnError: false,
    refetchOnMount: 'always',
  });

  const createMutation = useMutation({
    mutationFn: (kasittely: YKKysymysDTO) =>
      postYhteinenKasittely(hakemusOid, kasittely),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey });
    },
  });

  const answerMutation = useMutation({
    mutationFn: (payload: YKVastausDTO) =>
      patchYhteinenKasittelyVastaus(hakemusOid, payload),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey });
    },
  });

  const messagesReadMutation = useMutation({
    mutationFn: (viestiId: string) =>
      patchYhteinenKasittelyLuettu(hakemusOid, viestiId),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey });
    },
  });

  const deleteMutation = useMutation({
    mutationFn: (viestiId: string) =>
      deleteYhteinenKasittely(hakemusOid, viestiId),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey });
    },
  });

  return {
    ...query,
    kasittelyt: query.data,
    isKasittelytLoading: query.isLoading,
    luoUusiKasittely: (k: YKKysymysDTO) => createMutation.mutate(k),
    vastaaKasittelyyn: (p: YKVastausDTO) => answerMutation.mutate(p),
    viestiLuettu: (viestiId: string) => messagesReadMutation.mutate(viestiId),
    updateError: createMutation.error ?? answerMutation.error,
    answerIsPending: answerMutation.isPending,
    poistaViesti: (viestiId: string) => deleteMutation.mutate(viestiId),
    deleteError: deleteMutation.error,
    deleteSuccess: deleteMutation.isSuccess,
    deletePending: deleteMutation.isPending,
  };
};
