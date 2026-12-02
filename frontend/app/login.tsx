import { Redirect } from 'expo-router'
import { useState } from 'react'
import { ScrollView, StyleSheet, Text, View } from 'react-native'
import { Banner } from '../src/components/Banner'
import { Button } from '../src/components/Button'
import { Card } from '../src/components/Card'
import { Field } from '../src/components/Field'
import { Marca } from '../src/components/Marca'
import { Skeleton } from '../src/components/Skeleton'
import { useSessao } from '../src/hooks/useSessao'
import { cor, fonte } from '../src/theme'

/** Login do atendente: nome + PIN do balcão (ATENDENTE_SENHA no gateway). Gira o cookie de sessão. */
export default function Login() {
  const { sessao, verificando, erro, entrar, recarregar, limparErro } = useSessao()
  const [nome, setNome] = useState('')
  const [pin, setPin] = useState('')
  const [enviando, setEnviando] = useState(false)

  if (sessao?.autenticado) return <Redirect href="/" />

  const pronto = nome.trim().length > 0 && pin.length > 0

  async function enviar() {
    if (!pronto || enviando) return
    setEnviando(true)
    const ok = await entrar(nome.trim(), pin)
    setEnviando(false)
    if (!ok) setPin('')
  }

  return (
    <ScrollView style={st.fundo} contentContainerStyle={st.pagina}>
      <View role="banner" style={st.faixa}>
        <View style={st.interno}>
          <Marca tag="Acesso do atendente" />
        </View>
      </View>

      <View role="main" style={st.conteudo}>
        {erro && (
          <Banner
            tipo="erro"
            titulo={sessao ? 'Não foi possível entrar' : 'Gateway indisponível'}
            texto={erro}
            acao={sessao ? { label: 'Fechar aviso', onPress: limparErro } : { label: 'Tentar novamente', onPress: () => { limparErro(); void recarregar() } }}
          />
        )}

        <Card titulo="Entrar no balcão" subtitulo="Informe seu nome e o PIN compartilhado do balcão.">
          {verificando ? (
            <Skeleton linhas={2} />
          ) : (
            <View style={st.form}>
              <Field label="Seu nome" placeholder="Ex.: Ana…" value={nome} maxLength={60} autoComplete="name" onChangeText={setNome} onSubmitEditing={() => void enviar()} />
              <Field
                label="PIN do balcão"
                placeholder="••••"
                value={pin}
                maxLength={32}
                secureTextEntry
                keyboardType="number-pad"
                autoComplete="current-password"
                onChangeText={setPin}
                onSubmitEditing={() => void enviar()}
              />
              <Button label="Entrar" carregando={enviando} labelCarregando="Entrando…" disabled={!pronto} onPress={() => void enviar()} />
            </View>
          )}
          <Text style={st.nota}>
            Você já navega com uma sessão de visitante (cookie <Text style={st.mono}>graocafe_session</Text>, HttpOnly).
            Ao entrar, o gateway descarta esse token e emite outro, de atendente.
          </Text>
        </Card>
      </View>
    </ScrollView>
  )
}

const st = StyleSheet.create({
  fundo: { flex: 1, backgroundColor: cor.fundo },
  pagina: { paddingBottom: 56 },
  faixa: { width: '100%', backgroundColor: cor.verde, borderBottomWidth: 4, borderBottomColor: cor.dourado, paddingHorizontal: 16, paddingVertical: 20, alignItems: 'center' },
  interno: { width: '100%', maxWidth: 440 },
  conteudo: { width: '100%', maxWidth: 440, alignSelf: 'center', padding: 16, paddingTop: 32, gap: 16 },
  form: { gap: 14 },
  nota: { fontFamily: fonte.corpo, fontSize: 13, lineHeight: 19, color: cor.suave },
  mono: { fontFamily: 'ui-monospace, Menlo, Consolas, monospace' },
})
