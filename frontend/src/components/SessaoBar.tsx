import { useState } from 'react'
import { StyleSheet, Text, View } from 'react-native'
import { cor, fonte } from '../theme'
import { Button } from './Button'
import { Field } from './Field'

type Props = {
  atendente: string | null
  onIniciar: (nome: string) => Promise<boolean>
  onEncerrar: () => Promise<boolean>
}

/** Faixa de marca em verde + sessão do atendente (cookie graocafe_session no gateway). */
export function SessaoBar({ atendente, onIniciar, onEncerrar }: Props) {
  const [nome, setNome] = useState('')
  const [salvando, setSalvando] = useState(false)

  async function entrar() {
    if (!nome.trim()) return
    setSalvando(true)
    if (await onIniciar(nome.trim())) setNome('')
    setSalvando(false)
  }

  return (
    <View role="banner" style={st.faixa}>
      <View style={st.interno}>
        <View style={st.marca}>
          <View style={st.selo} aria-hidden>
            <Text style={st.seloTxt}>GC</Text>
          </View>
          <View>
            <Text role="heading" aria-level={1} style={st.logo}>Grão Café</Text>
            <Text style={st.tag}>Balcão · cardápio e pedidos</Text>
          </View>
        </View>

        {atendente ? (
          <View style={st.sessao}>
            <View style={st.quem}>
              <View style={st.ponto} aria-hidden />
              <View>
                <Text style={st.nome}>{atendente}</Text>
                <Text style={st.cookie}>Sessão ativa · cookie <Text style={st.mono}>graocafe_session</Text></Text>
              </View>
            </View>
            <Button label="Encerrar sessão" variante="contorno" onPress={() => void onEncerrar()} />
          </View>
        ) : (
          <View style={st.sessao}>
            <View style={st.campo}>
              <Field escuro label="Atendente" placeholder="Seu nome…" value={nome} maxLength={60} onChangeText={setNome} onSubmitEditing={() => void entrar()} />
            </View>
            <Button label="Iniciar sessão" carregando={salvando} disabled={!nome.trim()} onPress={() => void entrar()} />
          </View>
        )}
      </View>
    </View>
  )
}

const st = StyleSheet.create({
  faixa: { width: '100%', backgroundColor: cor.verde, borderBottomWidth: 4, borderBottomColor: cor.dourado, paddingHorizontal: 16, paddingVertical: 20, alignItems: 'center' },
  interno: { width: '100%', maxWidth: 1120, flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', justifyContent: 'space-between', gap: 16 },
  marca: { flexDirection: 'row', alignItems: 'center', gap: 14 },
  selo: { width: 52, height: 52, borderRadius: 26, borderWidth: 2, borderColor: cor.dourado, alignItems: 'center', justifyContent: 'center' },
  seloTxt: { fontFamily: fonte.titulo, fontSize: 20, fontWeight: '700', color: cor.dourado },
  logo: { fontFamily: fonte.titulo, fontSize: 30, fontWeight: '700', color: '#FFFFFF' },
  tag: { fontFamily: fonte.corpo, fontSize: 14, color: '#CFE0D9' },
  sessao: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'flex-end', gap: 12, minWidth: 0, flexGrow: 1, justifyContent: 'flex-end' },
  campo: { flexGrow: 1, flexBasis: 200, minWidth: 0, maxWidth: 320 },
  quem: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  ponto: { width: 10, height: 10, borderRadius: 5, backgroundColor: '#5DD39E' },
  nome: { fontFamily: fonte.corpo, fontSize: 16, fontWeight: '700', color: '#FFFFFF' },
  cookie: { fontFamily: fonte.corpo, fontSize: 12, color: '#CFE0D9' },
  mono: { fontFamily: 'ui-monospace, Menlo, Consolas, monospace' },
})
