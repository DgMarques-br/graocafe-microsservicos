import { useMemo, useState } from 'react'
import { Pressable, StyleSheet, Text, View, type PressableStateCallbackType } from 'react-native'
import { brl, quando } from '../format'
import { cor, fonte } from '../theme'
import type { Item, NovoPedido, Pedido } from '../types'
import { Badge } from './Badge'
import { Banner } from './Banner'
import { Button } from './Button'
import { Card } from './Card'
import { Field } from './Field'
import { Skeleton } from './Skeleton'

type Estado = PressableStateCallbackType & { hovered?: boolean }

type Props = {
  itens: Item[]
  pedidos: Pedido[]
  cache: boolean
  carregando: boolean
  atendente: string | null
  onCriar: (p: NovoPedido) => Promise<boolean>
  onInvalido: (msg: string) => void
}

export function PedidosPanel({ itens, pedidos, cache, carregando, atendente, onCriar, onInvalido }: Props) {
  const [cliente, setCliente] = useState('')
  const [itemId, setItemId] = useState('')
  const [quantidade, setQuantidade] = useState(1)
  const [salvando, setSalvando] = useState(false)

  const disponiveis = useMemo(() => itens.filter((i) => i.disponivel), [itens])
  const escolhido = disponiveis.find((i) => i.id === itemId)
  const estimado = escolhido ? escolhido.preco * quantidade : 0
  const recentes = useMemo(() => [...pedidos].sort((a, b) => b.criadoEm.localeCompare(a.criadoEm)), [pedidos])

  async function criar() {
    const nome = cliente.trim() || atendente || ''
    if (!nome || !escolhido) return onInvalido('Informe o cliente e escolha um item do cardápio para criar o pedido.')
    setSalvando(true)
    const ok = await onCriar({ cliente: nome, itemId: escolhido.id, quantidade })
    if (ok) { setCliente(''); setQuantidade(1); setItemId('') }
    setSalvando(false)
  }

  return (
    <Card titulo="Pedidos" subtitulo={`${pedidos.length} ${pedidos.length === 1 ? 'pedido no histórico' : 'pedidos no histórico'}`}>
      {cache && (
        <Banner tipo="cache" titulo="Dados do cache" texto="O serviço de pedidos está temporariamente indisponível. O histórico pode estar desatualizado." />
      )}

      <View style={st.form}>
        <Field label="Cliente" placeholder={atendente ? `Padrão: ${atendente}…` : 'Nome do cliente…'} value={cliente} maxLength={80} onChangeText={setCliente} />

        <Text style={st.rotulo}>Item</Text>
        {disponiveis.length === 0 ? (
          <Text style={st.vazio}>Cadastre um item disponível no cardápio para começar.</Text>
        ) : (
          <View role="radiogroup" aria-label="Item do pedido" style={st.opcoes}>
            {disponiveis.map((i) => {
              const on = i.id === itemId
              return (
                <Pressable
                  key={i.id}
                  role="radio"
                  aria-checked={on}
                  onPress={() => setItemId(i.id)}
                  style={(s) => [st.opcao, on && st.opcaoOn, (s as Estado).hovered && !on && st.opcaoHover]}
                >
                  <Text style={st.opcaoNome} numberOfLines={2}>{i.nome}</Text>
                  <Text style={st.opcaoPreco}>{brl(i.preco)}</Text>
                </Pressable>
              )
            })}
          </View>
        )}

        <View style={st.rodape}>
          <View style={st.qtd}>
            <Text style={st.rotulo}>Quantidade</Text>
            <View style={st.stepper}>
              <Pressable role="button" aria-label="Diminuir quantidade" disabled={quantidade <= 1} onPress={() => setQuantidade((q) => Math.max(1, q - 1))} style={[st.passo, quantidade <= 1 && st.passoOff]}>
                <Text style={st.passoTxt} aria-hidden>−</Text>
              </Pressable>
              <Text style={st.qtdValor} aria-live="polite">{quantidade}</Text>
              <Pressable role="button" aria-label="Aumentar quantidade" disabled={quantidade >= 50} onPress={() => setQuantidade((q) => Math.min(50, q + 1))} style={[st.passo, quantidade >= 50 && st.passoOff]}>
                <Text style={st.passoTxt} aria-hidden>+</Text>
              </Pressable>
            </View>
          </View>
          <View style={st.total}>
            <Text style={st.rotulo}>Total estimado</Text>
            <Text style={st.totalValor}>{brl(estimado)}</Text>
          </View>
        </View>
        <Button label="Criar pedido" carregando={salvando} disabled={!escolhido} onPress={() => void criar()} />
      </View>

      {carregando && pedidos.length === 0 ? (
        <Skeleton />
      ) : recentes.length === 0 ? (
        <Text style={st.vazio}>Nenhum pedido ainda.</Text>
      ) : (
        <View role="list">
          {recentes.map((p) => (
            <View key={p.id} role="listitem" style={st.pedido}>
              <View style={st.info}>
                <Text style={st.pedidoNome} numberOfLines={2}>{p.quantidade}× {p.nomeItem}</Text>
                <Text style={st.meta}>{p.cliente} · {quando(p.criadoEm)}</Text>
                <Badge label="Confirmado no cardápio" tom="ok" />
              </View>
              <Text style={st.totalPedido}>{brl(p.total)}</Text>
            </View>
          ))}
        </View>
      )}
    </Card>
  )
}

const st = StyleSheet.create({
  form: { gap: 12 },
  rotulo: { fontFamily: fonte.corpo, fontSize: 13, fontWeight: '600', color: cor.suave },
  vazio: { fontFamily: fonte.corpo, fontSize: 15, color: cor.suave, paddingVertical: 8 },
  opcoes: { gap: 8 },
  opcao: { minHeight: 48, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 12, paddingHorizontal: 14, paddingVertical: 8, borderRadius: 12, borderWidth: 1, borderColor: '#A8B3AE', backgroundColor: '#FFFFFF', cursor: 'pointer' },
  opcaoHover: { borderColor: cor.acao, backgroundColor: cor.acaoFundo },
  opcaoOn: { borderColor: cor.acao, borderWidth: 2, backgroundColor: cor.acaoFundo },
  opcaoNome: { flex: 1, minWidth: 0, fontFamily: fonte.corpo, fontSize: 15, fontWeight: '600', color: cor.tinta },
  opcaoPreco: { fontFamily: fonte.corpo, fontSize: 15, fontWeight: '700', color: cor.tinta, fontVariant: ['tabular-nums'] },
  rodape: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'flex-end', justifyContent: 'space-between', gap: 16 },
  qtd: { gap: 6 },
  stepper: { flexDirection: 'row', alignItems: 'center', gap: 4 },
  passo: { width: 44, height: 44, borderRadius: 10, borderWidth: 1, borderColor: '#A8B3AE', backgroundColor: '#FFFFFF', alignItems: 'center', justifyContent: 'center', cursor: 'pointer' },
  passoOff: { opacity: 0.4, cursor: 'auto' },
  passoTxt: { fontSize: 22, color: cor.tinta, fontFamily: fonte.corpo },
  qtdValor: { minWidth: 36, textAlign: 'center', fontFamily: fonte.corpo, fontSize: 18, fontWeight: '700', color: cor.tinta, fontVariant: ['tabular-nums'] },
  total: { gap: 2, alignItems: 'flex-end' },
  totalValor: { fontFamily: fonte.titulo, fontSize: 28, fontWeight: '700', color: cor.tinta, fontVariant: ['tabular-nums'] },
  pedido: { flexDirection: 'row', alignItems: 'flex-start', justifyContent: 'space-between', gap: 12, paddingVertical: 12, borderTopWidth: 1, borderTopColor: cor.borda },
  info: { flex: 1, minWidth: 0, gap: 4 },
  pedidoNome: { fontFamily: fonte.corpo, fontSize: 16, fontWeight: '600', color: cor.tinta },
  meta: { fontFamily: fonte.corpo, fontSize: 13, color: cor.suave },
  totalPedido: { fontFamily: fonte.corpo, fontSize: 16, fontWeight: '700', color: cor.tinta, fontVariant: ['tabular-nums'] },
})
