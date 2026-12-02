import { useState } from 'react'
import { Pressable, StyleSheet, Text, View, type PressableStateCallbackType } from 'react-native'
import { cor, fonte } from '../theme'

type Estado = PressableStateCallbackType & { hovered?: boolean }

type Props = {
  /** Nome do que será excluído, para o leitor de tela ("Excluir Espresso"). */
  alvo: string
  onConfirmar: () => Promise<boolean>
}

/** Exclusão em dois toques: "Excluir" → "Confirmar" / "Cancelar". Funciona igual na web e no celular. */
export function BotaoExcluir({ alvo, onConfirmar }: Props) {
  const [confirmando, setConfirmando] = useState(false)
  const [excluindo, setExcluindo] = useState(false)

  async function confirmar() {
    setExcluindo(true)
    const ok = await onConfirmar()
    // Se deu certo a linha some da lista; se falhou, volta ao estado inicial.
    if (!ok) {
      setExcluindo(false)
      setConfirmando(false)
    }
  }

  if (!confirmando) {
    return (
      <Pressable
        role="button"
        aria-label={`Excluir ${alvo}`}
        onPress={() => setConfirmando(true)}
        style={(s) => [st.base, st.discreto, (s as Estado).hovered && st.discretoHover]}
      >
        <Text style={st.discretoTxt}>Excluir</Text>
      </Pressable>
    )
  }

  return (
    <View style={st.linha}>
      <Pressable
        role="button"
        aria-label={`Confirmar exclusão de ${alvo}`}
        accessibilityState={{ busy: excluindo, disabled: excluindo }}
        disabled={excluindo}
        onPress={() => void confirmar()}
        style={(s) => [st.base, st.perigo, (s as Estado).hovered && st.perigoHover, excluindo && st.off]}
      >
        <Text style={st.perigoTxt}>{excluindo ? 'Excluindo…' : 'Confirmar'}</Text>
      </Pressable>
      {!excluindo && (
        <Pressable
          role="button"
          aria-label="Cancelar exclusão"
          onPress={() => setConfirmando(false)}
          style={(s) => [st.base, st.discreto, (s as Estado).hovered && st.discretoHover]}
        >
          <Text style={st.discretoTxt}>Cancelar</Text>
        </Pressable>
      )}
    </View>
  )
}

const st = StyleSheet.create({
  linha: { flexDirection: 'row', gap: 6, flexWrap: 'wrap', justifyContent: 'flex-end' },
  base: { minHeight: 36, paddingHorizontal: 12, borderRadius: 999, alignItems: 'center', justifyContent: 'center', cursor: 'pointer' },
  discreto: { borderWidth: 1, borderColor: cor.borda, backgroundColor: '#FFFFFF' },
  discretoHover: { borderColor: cor.erroBorda, backgroundColor: cor.erroFundo },
  discretoTxt: { fontFamily: fonte.corpo, fontSize: 13, fontWeight: '600', color: cor.erro },
  perigo: { backgroundColor: cor.erro },
  perigoHover: { backgroundColor: '#5E140B' },
  perigoTxt: { fontFamily: fonte.corpo, fontSize: 13, fontWeight: '700', color: '#FFFFFF' },
  off: { opacity: 0.6, cursor: 'auto' },
})
