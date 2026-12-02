"use client";

import { RotuloCampo } from "@/components/rotulo-campo";
import { campo } from "@/lib/estilos";

export type Anamnese = {
  problemasSaude: string;
  tempoTreino: string;
  lesao: string;
  movimentosLimitados: string;
};

export function CamposAnamnese({
  valores,
  aoMudar,
  colunaDupla = false,
}: {
  valores: Anamnese;
  aoMudar: (campo: keyof Anamnese, valor: string) => void;
  colunaDupla?: boolean;
}) {
  const classe = colunaDupla ? "text-sm sm:col-span-2" : "block text-sm";
  return (
    <>
      <label className={classe}>
        <RotuloCampo texto="Problemas de saúde" pendente={!valores.problemasSaude.trim()} />
        <textarea
          required
          maxLength={500}
          rows={2}
          placeholder="Nenhum, ou descreva. Ex.: pressão alta"
          value={valores.problemasSaude}
          onChange={(evento) => aoMudar("problemasSaude", evento.target.value)}
          className={`${campo} mt-1`}
        />
      </label>
      <label className={classe}>
        <RotuloCampo texto="Há quanto tempo treina" pendente={!valores.tempoTreino.trim()} />
        <input
          required
          maxLength={120}
          placeholder="Ex.: 6 meses"
          value={valores.tempoTreino}
          onChange={(evento) => aoMudar("tempoTreino", evento.target.value)}
          className={`${campo} mt-1`}
        />
      </label>
      <label className={classe}>
        <RotuloCampo texto="Lesão" pendente={!valores.lesao.trim()} />
        <textarea
          required
          maxLength={500}
          rows={2}
          placeholder="Nenhuma, ou descreva. Ex.: joelho direito"
          value={valores.lesao}
          onChange={(evento) => aoMudar("lesao", evento.target.value)}
          className={`${campo} mt-1`}
        />
      </label>
      <label className={classe}>
        <RotuloCampo texto="Movimentos limitados" pendente={!valores.movimentosLimitados.trim()} />
        <textarea
          required
          maxLength={500}
          rows={2}
          placeholder="Nenhum, ou descreva. Ex.: não eleva o braço"
          value={valores.movimentosLimitados}
          onChange={(evento) => aoMudar("movimentosLimitados", evento.target.value)}
          className={`${campo} mt-1`}
        />
      </label>
    </>
  );
}
