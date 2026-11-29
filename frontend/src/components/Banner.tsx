import { StyleSheet, Text, View } from 'react-native'
import { cor, fonte } from '../theme'
import { Button } from './Button'

type Props = {
  tipo: 'cache' | 'indisponivel' | 'erro'
  titulo: string
  texto: string
  acao?: { label: string; onPress: () => void }
}

/** Avisos de resiliência: cache (amarelo, discreto) e 503/erro (vermelho, com ação). */
export function Banner({ tipo, titulo, texto, acao }: Props) {
  const aviso = tipo === 'cache'
  return (
    <View
      role={aviso ? 'status' : 'alert'}
      aria-live={aviso ? 'polite' : 'assertive'}
      style={[st.base, aviso ? st.aviso : st.erro]}
    >
      <View style={st.corpo}>
        <Text style={[st.titulo, { color: aviso ? cor.aviso : cor.erro }]}>{titulo}</Text>
        <Text style={[st.texto, { color: aviso ? cor.aviso : cor.erro }]}>{texto}</Text>
      </View>
      {acao ? <Button label={acao.label} onPress={acao.onPress} variante="secundario" /> : null}
    </View>
  )
}

const st = StyleSheet.create({
  base: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', gap: 12, padding: 14, borderRadius: 10, borderWidth: 1, borderLeftWidth: 5 },
  aviso: { backgroundColor: cor.avisoFundo, borderColor: cor.avisoBorda },
  erro: { backgroundColor: cor.erroFundo, borderColor: cor.erroBorda },
  corpo: { flexGrow: 1, flexBasis: 240, minWidth: 0, gap: 2 },
  titulo: { fontFamily: fonte.corpo, fontSize: 15, fontWeight: '700' },
  texto: { fontFamily: fonte.corpo, fontSize: 14, lineHeight: 20 },
})
