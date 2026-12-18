import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';

import { useEditableState } from '@/src/hooks/useEditableState';
import { doApiFetch, doApiPut } from '@/src/lib/tutu-backend/api';
import { SuoritetutToimenpiteet } from '@/src/lib/types/suoritetutToimenpiteet';

const getSuoritetutToimenpiteet = async (
  hakemusOid: string | undefined,
): Promise<SuoritetutToimenpiteet> => {
  return await doApiFetch(
    `hakemus/${hakemusOid}/suoritetut-toimenpiteet`,
    undefined,
    'no-store',
  );
};

const putSuoritetutToimenpiteet = (
  hakemusOid: string,
  suoritetutToimenpiteet: SuoritetutToimenpiteet,
) => {
  return doApiPut(
    `hakemus/${hakemusOid}/suoritetut-toimenpiteet`,
    suoritetutToimenpiteet,
  );
};

export const useSuoritetutToimenpiteet = (hakemusOid?: string) => {
  const queryClient = useQueryClient();
  const queryKey = ['suoritetutToimenpiteet', hakemusOid];

  const {
    data: suoritetutToimenpiteet,
    error: queryError,
    isLoading: queryLoading,
  } = useQuery<SuoritetutToimenpiteet>({
    queryKey,
    queryFn: () => getSuoritetutToimenpiteet(hakemusOid),
    enabled: !!hakemusOid,
  });

  const {
    mutate,
    isPending: isUpdateOngoing,
    isSuccess: isUpdateSuccess,
    error: updateError,
  } = useMutation({
    mutationFn: (toimenpiteet: SuoritetutToimenpiteet) =>
      putSuoritetutToimenpiteet(hakemusOid!, toimenpiteet),
    onSuccess: async (response) => {
      const paivitetyt = await response.json();
      queryClient.setQueryData(queryKey, paivitetyt);
    },
  });

  const state = useEditableState(suoritetutToimenpiteet, mutate);

  return {
    suoritetutToimenpiteet: state.editedData,
    paivitaSuoritetutToimenpiteet: state.updateLocal,
    tallennaSuoritetutToimenpiteet: state.save,
    hasChanges: state.hasChanges,
    discard: state.discard,
    queryError,
    queryLoading,
    isUpdateOngoing,
    isUpdateSuccess,
    updateError,
  };
};
