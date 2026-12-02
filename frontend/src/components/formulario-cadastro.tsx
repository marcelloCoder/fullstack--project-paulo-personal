"use client";

import { CamposAnamnese } from "@/components/campos-anamnese";
import { CampoSenha } from "@/components/campo-senha";
import { RotuloCampo } from "@/components/rotulo-campo";
import { useAuth } from "@/components/provedor-auth";
import { ApiError, api } from "@/lib/api";
import { botaoAcao, campo } from "@/lib/estilos";
import { exemplos } from "@/lib/exemplos-campos";
import { mascararTelefone } from "@/lib/telefone";
import { textoParaAltura, textoParaIdade, textoParaPeso } from "@/lib/peso";
import type { Usuario } from "@/lib/tipos";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState, type FormEvent } from "react";

export function FormularioCadastro() {
  const { definirUsuario } = useAuth();
  const router = useRouter();
  const [nome, setNome] = useState("");
  const [email, setEmail] = useState("");
  const [telefone, setTelefone] = useState("");
  const [idade, setIdade] = useState("");
  const [profissao, setProfissao] = useState("");
  const [altura, setAltura] = useState("");
  const [peso, setPeso] = useState("");
  const [objetivo, setObjetivo] = useState("");
  const [problemasSaude, setProblemasSaude] = useState("");
  const [tempoTreino, setTempoTreino] = useState("");
  const [lesao, setLesao] = useState("");
  const [movimentosLimitados, setMovimentosLimitados] = useState("");
  const [senha, setSenha] = useState("");
  const [confirmacaoSenha, setConfirmacaoSenha] = useState("");
  const [erro, setErro] = useState("");
  const [enviando, setEnviando] = useState(false);

  async function cadastrar(evento: FormEvent) {
    evento.preventDefault();
    setErro("");
    const idadeNumero = textoParaIdade(idade);
    if (idadeNumero === null) {
      setErro("Informe a idade em anos, por exemplo 28.");
      return;
    }
    const alturaM = textoParaAltura(altura);
    if (alturaM === null) {
      setErro("Informe a altura em metros, por exemplo 1,70.");
      return;
    }
    const pesoKg = textoParaPeso(peso);
    if (pesoKg === null) {
      setErro("Informe o peso em kg, por exemplo 72,5.");
      return;
    }
    if (
      !telefone.trim() ||
      !profissao.trim() ||
      !objetivo.trim() ||
      !problemasSaude.trim() ||
      !tempoTreino.trim() ||
      !lesao.trim() ||
      !movimentosLimitados.trim()
    ) {
      setErro("Preencha telefone, profissão, objetivo e os dados de saúde.");
      return;
    }
    if (senha !== confirmacaoSenha) {
      setErro("As senhas não conferem.");
      return;
    }
    setEnviando(true);
    try {
      const usuario = await api<Usuario>("/api/auth/register", {
        method: "POST",
        body: JSON.stringify({
          nome,
          email,
          telefone,
          senha,
          idade: idadeNumero,
          profissao,
          alturaM,
          pesoKg,
          objetivo,
          problemasSaude,
          tempoTreino,
          lesao,
          movimentosLimitados,
        }),
      });
      definirUsuario(usuario);
      router.push("/app");
    } catch (falha) {
      setErro(falha instanceof ApiError ? falha.message : "Não foi possível cadastrar.");
    } finally {
      setEnviando(false);
    }
  }

  return (
    <form
      onSubmit={cadastrar}
      className="mx-auto mt-8 max-w-md space-y-4 rounded-md border border-linha bg-cartao p-6"
    >
      <label className="block text-sm">
        <RotuloCampo texto="Nome" pendente={!nome.trim()} />
        <input required placeholder={exemplos.nome} value={nome} onChange={(evento) => setNome(evento.target.value)} className={`${campo} mt-1`} />
      </label>
      <label className="block text-sm">
        <RotuloCampo texto="E-mail" pendente={!email.trim()} />
        <input
          type="email"
          required
          autoComplete="email"
          placeholder={exemplos.email}
          value={email}
          onChange={(evento) => setEmail(evento.target.value)}
          className={`${campo} mt-1`}
        />
      </label>
      <label className="block text-sm">
        <RotuloCampo texto="Telefone" pendente={!telefone.trim()} />
        <input
          required
          placeholder={exemplos.telefone}
          inputMode="tel"
          autoComplete="tel"
          value={telefone}
          onChange={(evento) => setTelefone(mascararTelefone(evento.target.value))}
          className={`${campo} mt-1`}
        />
      </label>
      <label className="block text-sm">
        <RotuloCampo texto="Idade" pendente={!idade.trim()} />
        <input
          required
          inputMode="numeric"
          placeholder={exemplos.idade}
          value={idade}
          onChange={(evento) => setIdade(evento.target.value)}
          className={`${campo} mt-1`}
        />
      </label>
      <label className="block text-sm">
        <RotuloCampo texto="Profissão" pendente={!profissao.trim()} />
        <input
          required
          placeholder={exemplos.profissao}
          value={profissao}
          onChange={(evento) => setProfissao(evento.target.value)}
          className={`${campo} mt-1`}
        />
      </label>
      <label className="block text-sm">
        <RotuloCampo texto="Altura (m)" pendente={!altura.trim()} />
        <input
          required
          inputMode="decimal"
          placeholder={exemplos.altura}
          value={altura}
          onChange={(evento) => setAltura(evento.target.value)}
          className={`${campo} mt-1`}
        />
      </label>
      <label className="block text-sm">
        <RotuloCampo texto="Peso (kg)" pendente={!peso.trim()} />
        <input
          required
          inputMode="decimal"
          placeholder={exemplos.peso}
          value={peso}
          onChange={(evento) => setPeso(evento.target.value)}
          className={`${campo} mt-1`}
        />
      </label>
      <label className="block text-sm">
        <RotuloCampo texto="Objetivo" pendente={!objetivo.trim()} />
        <input
          required
          placeholder={exemplos.objetivo}
          value={objetivo}
          onChange={(evento) => setObjetivo(evento.target.value)}
          className={`${campo} mt-1`}
        />
      </label>
      <CamposAnamnese
        valores={{ problemasSaude, tempoTreino, lesao, movimentosLimitados }}
        aoMudar={(nome, valor) => {
          if (nome === "problemasSaude") setProblemasSaude(valor);
          if (nome === "tempoTreino") setTempoTreino(valor);
          if (nome === "lesao") setLesao(valor);
          if (nome === "movimentosLimitados") setMovimentosLimitados(valor);
        }}
      />
      <CampoSenha rotulo="Senha" valor={senha} aoMudar={setSenha} obrigatorio minimo={8} autoComplete="new-password" />
      <CampoSenha
        rotulo="Confirmar senha"
        valor={confirmacaoSenha}
        aoMudar={setConfirmacaoSenha}
        obrigatorio
        minimo={8}
        autoComplete="new-password"
      />
      <p className="text-sm text-muted">Mínimo de 8 caracteres. Campos com * precisam ser preenchidos.</p>
      {erro && <p className="text-sm text-acao">{erro}</p>}
      <button type="submit" disabled={enviando} className={`${botaoAcao} w-full`}>
        {enviando ? "Criando conta..." : "Criar conta"}
      </button>
      <p className="text-sm text-muted">
        Já tem conta?{" "}
        <Link href="/login" className="text-acao">
          Entrar
        </Link>
      </p>
    </form>
  );
}
