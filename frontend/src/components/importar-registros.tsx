"use client";

import { ApiError, api } from "@/lib/api";
import { rotuloDiasSemana } from "@/lib/dias-semana";
import { botaoAcao, botaoSecundario, campo } from "@/lib/estilos";
import { useRef, useState } from "react";

type ExercicioImportado = {
  nome: string;
  series: number;
  repeticoes: number;
  cargaKg: number;
  descansoSegundos: number;
  observacao: string | null;
};

type TreinoImportado = {
  nome: string;
  observacao: string | null;
  diasSemana: number[];
  exercicios: ExercicioImportado[];
};

type FichaImportada = {
  titulo: string;
  objetivo: string | null;
  observacao: string | null;
  inicio: string;
  treinos: TreinoImportado[];
};

type ItemImportacao = {
  aceito: boolean;
  motivo: string | null;
  nome: string | null;
  email: string | null;
  telefone: string | null;
  idade: number | null;
  profissao: string | null;
  alturaM: number | null;
  pesoKg: number | null;
  objetivo: string | null;
  problemasSaude: string | null;
  tempoTreino: string | null;
  lesao: string | null;
  movimentosLimitados: string | null;
  observacao: string | null;
  fichas: FichaImportada[];
};

type PreviaImportacao = {
  itens: ItemImportacao[];
};

type ResultadoImportacaoItem = {
  gravado: boolean;
  motivo: string | null;
  alunoId: number | null;
  nome: string | null;
  email: string | null;
  senhaTemporaria: string | null;
  fichasCriadas: number;
};

type ResultadoImportacao = {
  itens: ResultadoImportacaoItem[];
};

const LIMITE_BYTES = 10 * 1024 * 1024;

export function ImportarRegistros({
  alunoId,
  aoConcluir,
}: {
  alunoId?: number;
  aoConcluir: () => void;
}) {
  const arquivoRef = useRef<HTMLInputElement>(null);
  const [arquivo, setArquivo] = useState<File | null>(null);
  const [lendo, setLendo] = useState(false);
  const [confirmando, setConfirmando] = useState(false);
  const [erro, setErro] = useState("");
  const [previa, setPrevia] = useState<PreviaImportacao | null>(null);
  const [resultado, setResultado] = useState<ResultadoImportacao | null>(null);
  const [senhaCopiada, setSenhaCopiada] = useState<string | null>(null);

  const aceitos = previa?.itens.filter((item) => item.aceito) ?? [];
  const naFichaDoAluno = alunoId != null;

  function limpar() {
    setArquivo(null);
    setPrevia(null);
    setResultado(null);
    setErro("");
    setSenhaCopiada(null);
    if (arquivoRef.current) arquivoRef.current.value = "";
  }

  async function lerArquivo() {
    if (!arquivo) {
      setErro("Escolha um arquivo para importar.");
      return;
    }
    if (arquivo.size > LIMITE_BYTES) {
      setErro("O arquivo pode ter no máximo 10 MB.");
      return;
    }
    setLendo(true);
    setErro("");
    setPrevia(null);
    setResultado(null);
    setSenhaCopiada(null);
    const corpo = new FormData();
    corpo.set("arquivo", arquivo);
    if (alunoId != null) corpo.set("alunoId", String(alunoId));
    try {
      const resposta = await api<PreviaImportacao>("/api/admin/importacoes/previa", {
        method: "POST",
        body: corpo,
      });
      setPrevia(resposta);
    } catch (falha) {
      setErro(falha instanceof ApiError ? falha.message : "Não foi possível ler o arquivo.");
    } finally {
      setLendo(false);
    }
  }

  async function confirmar() {
    if (aceitos.length === 0) return;
    setConfirmando(true);
    setErro("");
    try {
      const resposta = await api<ResultadoImportacao>("/api/admin/importacoes/confirmar", {
        method: "POST",
        body: JSON.stringify({
          alunoId: alunoId ?? null,
          itens: aceitos.map((item) => ({
            nome: item.nome,
            email: item.email,
            telefone: item.telefone,
            idade: item.idade,
            profissao: item.profissao,
            alturaM: item.alturaM,
            pesoKg: item.pesoKg,
            objetivo: item.objetivo,
            problemasSaude: item.problemasSaude,
            tempoTreino: item.tempoTreino,
            lesao: item.lesao,
            movimentosLimitados: item.movimentosLimitados,
            observacao: item.observacao,
            fichas: item.fichas,
          })),
        }),
      });
      setResultado(resposta);
      setPrevia(null);
      if (resposta.itens.some((item) => item.gravado)) aoConcluir();
    } catch (falha) {
      setErro(falha instanceof ApiError ? falha.message : "Não foi possível importar os dados.");
    } finally {
      setConfirmando(false);
    }
  }

  async function copiar(senha: string) {
    try {
      await navigator.clipboard.writeText(senha);
      setSenhaCopiada(senha);
    } catch {
      setSenhaCopiada(null);
    }
  }

  return (
    <section className="rounded-md border border-linha bg-cartao p-4">
      <h2 className="font-display text-lg uppercase tracking-wide">Importar arquivo</h2>
      <p className="mt-2 text-sm text-muted">
        {naFichaDoAluno
          ? "Anexe um PDF, uma foto, um Word, uma planilha ou um CSV com as fichas e os treinos deste aluno. O perfil dele não será alterado."
          : "Anexe um PDF, uma foto, um Word, uma planilha ou um CSV com alunos, fichas e treinos. Quem já tem e-mail no site é recusado por inteiro."}
      </p>
      <p className="mt-1 text-sm text-muted">
        A leitura usa o assistente do servidor e o arquivo não fica salvo. Confira os dados antes de gravar.
      </p>
      <div className="mt-4 flex flex-wrap items-end gap-3">
        <label className="min-w-0 flex-1 text-sm">
          Arquivo
          <input
            ref={arquivoRef}
            type="file"
            accept=".pdf,.png,.jpg,.jpeg,.webp,.docx,.xlsx,.csv,application/pdf,image/png,image/jpeg,image/webp"
            className={`${campo} mt-1 file:mr-3 file:rounded-md file:border-0 file:bg-tinta file:px-3 file:py-1.5 file:text-sm file:text-white`}
            onChange={(evento) => {
              setArquivo(evento.target.files?.[0] ?? null);
              setPrevia(null);
              setResultado(null);
              setErro("");
            }}
          />
        </label>
        <button type="button" className={botaoAcao} disabled={lendo || confirmando} onClick={() => void lerArquivo()}>
          {lendo ? "Lendo arquivo..." : "Ler arquivo"}
        </button>
      </div>
      {erro && <p className="mt-3 text-sm text-acao">{erro}</p>}

      {previa && (
        <div className="mt-4 space-y-3">
          {previa.itens.map((item, indice) => (
            <article key={`${item.email ?? "sem-email"}-${indice}`} className="rounded-md border border-linha p-3">
              <p className="font-medium">
                {item.aceito ? (naFichaDoAluno ? "Fichas serão adicionadas" : "Será gravado") : "Recusado"}
                {item.nome ? ` · ${item.nome}` : ""}
                {item.email ? ` · ${item.email}` : ""}
              </p>
              {!naFichaDoAluno && item.aceito && (
                <p className="mt-1 text-sm text-muted">
                  {[item.telefone, item.profissao, item.objetivo].filter(Boolean).join(" · ")}
                </p>
              )}
              {item.motivo && <p className="mt-1 text-sm text-acao">{item.motivo}</p>}
              {item.fichas.length > 0 && (
                <ul className="mt-2 space-y-1 text-sm text-muted">
                  {item.fichas.map((ficha, indiceFicha) => (
                    <li key={`${ficha.titulo}-${indiceFicha}`}>
                      {ficha.titulo || "Ficha sem título"}
                      {ficha.inicio ? ` · ${ficha.inicio}` : ""}
                      {ficha.treinos.length > 0 && (
                        <span>
                          {" "}
                          ·{" "}
                          {ficha.treinos
                            .map((treino) => `${treino.nome} (${rotuloDiasSemana(treino.diasSemana)})`)
                            .join(", ")}
                        </span>
                      )}
                    </li>
                  ))}
                </ul>
              )}
            </article>
          ))}
          <div className="flex flex-wrap gap-3">
            <button
              type="button"
              className={botaoAcao}
              disabled={confirmando || aceitos.length === 0}
              onClick={() => void confirmar()}
            >
              {confirmando ? "Importando..." : "Confirmar importação"}
            </button>
            <button type="button" className={botaoSecundario} disabled={confirmando} onClick={limpar}>
              Cancelar
            </button>
          </div>
        </div>
      )}

      {resultado && (
        <div className="mt-4 space-y-3">
          {resultado.itens.map((item, indice) => {
            const senha = item.senhaTemporaria;
            return (
            <article key={`${item.email ?? "resultado"}-${indice}`} className="rounded-md border border-linha p-3">
              <p className="font-medium">
                {item.gravado ? "Gravado" : "Não gravado"}
                {item.nome ? ` · ${item.nome}` : ""}
                {item.email ? ` · ${item.email}` : ""}
              </p>
              {item.gravado && (
                <p className="mt-1 text-sm text-muted">
                  {item.fichasCriadas === 0
                    ? "Aluno cadastrado, sem ficha."
                    : item.fichasCriadas === 1
                      ? "1 ficha adicionada."
                      : `${item.fichasCriadas} fichas adicionadas.`}
                </p>
              )}
              {item.motivo && <p className="mt-1 text-sm text-acao">{item.motivo}</p>}
              {senha && (
                <div className="mt-2">
                  <p className="text-sm">
                    Senha temporária: <span className="font-mono">{senha}</span>
                  </p>
                  <p className="mt-1 text-sm text-muted">Anote a senha agora. Ela não será mostrada de novo.</p>
                  <button type="button" className={`${botaoSecundario} mt-2`} onClick={() => void copiar(senha)}>
                    {senhaCopiada === senha ? "Senha copiada" : "Copiar senha"}
                  </button>
                </div>
              )}
            </article>
            );
          })}
          <button type="button" className={botaoSecundario} onClick={limpar}>
            Nova importação
          </button>
        </div>
      )}
    </section>
  );
}
