import { useState } from 'react'
import { StyleSheet, Text, View } from 'react-native'
import { cor, fonte } from '../theme'
import { Button } from './Button'
import { Marca } from './Marca'

type Props = {
  atendente: string
  onSair: () => Promise<void>
}

/** Faixa de marca em verde + atendente logado (cookie graocafe_session no gateway). */
export function SessaoBar({ atendente, onSair }: Props) {
  const [saindo, setSaindo] = useState(false)

  async function sair() {
    setSaindo(true)
    await onSair()
    setSaindo(false)
  }

  return (
    <View role="banner" style={st.faixa}>
      <View style={st.interno}>
        <Marca />
        <View style={st.sessao}>
          <View style={st.quem}>
            <View style={st.ponto} aria-hidden />
            <View>
              <Text style={st.nome}>{atendente}</Text>
              <Text style={st.cookie}>Atendente · cookie <Text style={st.mono}>graocafe_session</Text></Text>
            </View>
          </View>
          <Button label="Sair" variante="contorno" carregando={saindo} labelCarregando="Saindo…" onPress={() => void sair()} />
        </View>
      </View>
    </View>
  )
}

const st = StyleSheet.create({
  faixa: { width: '100%', backgroundColor: cor.verde, borderBottomWidth: 4, borderBottomColor: cor.dourado, paddingHorizontal: 16, paddingVertical: 20, alignItems: 'center' },
  interno: { width: '100%', maxWidth: 1120, flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', justifyContent: 'space-between', gap: 16 },
  sessao: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', gap: 16, minWidth: 0, flexGrow: 1, justifyContent: 'flex-end' },
  quem: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  ponto: { width: 10, height: 10, borderRadius: 5, backgroundColor: '#5DD39E' },
  nome: { fontFamily: fonte.corpo, fontSize: 16, fontWeight: '700', color: '#FFFFFF' },
  cookie: { fontFamily: fonte.corpo, fontSize: 12, color: '#CFE0D9' },
  mono: { fontFamily: 'ui-monospace, Menlo, Consolas, monospace' },
})
