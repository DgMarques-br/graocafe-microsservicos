import { StyleSheet, Text, View } from 'react-native'
import { cor, fonte } from '../theme'

type Tom = 'neutro' | 'ok' | 'aviso' | 'acao'

const tons: Record<Tom, { bg: string; fg: string }> = {
  neutro: { bg: '#ECE8DF', fg: cor.tinta },
  ok: { bg: cor.okFundo, fg: cor.ok },
  aviso: { bg: cor.avisoFundo, fg: cor.aviso },
  acao: { bg: cor.acaoFundo, fg: cor.acaoHover },
}

export function Badge({ label, tom = 'neutro' }: { label: string; tom?: Tom }) {
  return (
    <View style={[st.badge, { backgroundColor: tons[tom].bg }]}>
      <Text style={[st.txt, { color: tons[tom].fg }]}>{label}</Text>
    </View>
  )
}

const st = StyleSheet.create({
  badge: { borderRadius: 999, paddingHorizontal: 10, paddingVertical: 3, alignSelf: 'flex-start' },
  txt: { fontFamily: fonte.corpo, fontSize: 12, fontWeight: '700' },
})
