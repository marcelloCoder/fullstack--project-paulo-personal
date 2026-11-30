import { FormularioLogin } from "@/components/formulario-login";
import type { Metadata } from "next";

export const metadata: Metadata = { title: "Entrar" };

export default function Login() {
  return (
    <div className="mx-auto max-w-6xl px-4 py-12">
      <h1 className="text-center font-display text-4xl uppercase tracking-wide">Entrar</h1>
      <p className="mt-3 text-center text-muted">Acesso à ficha de treino. A área de administração usa o mesmo login.</p>
      <FormularioLogin />
    </div>
  );
}
