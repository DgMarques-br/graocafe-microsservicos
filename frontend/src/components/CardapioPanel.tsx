import { useState } from 'react'
import { StyleSheet, Text, View } from 'react-native'
import { brl } from '../format'
import { cor, fonte } from '../theme'
import type { Categoria, Item, NovoItem } from '../types'
import { Badge } from './Badge'
import { Banner } from './Banner'
import { BotaoExcluir } from './BotaoExcluir'
import { Button } from './Button'
import { Card } from './Card'
import { Chip } from './Chip'
import { Field } from './Field'
import { Skeleton } from './Skeleton'

type Props = {
  itens: Item[]
  cache: boolean
  carregando: boolean
  onCriar: (i: NovoItem) => Promise<boolean>
  onRemover: (id: string) => Promise<boolean>
  onInvalido: (msg: string) => void
}

export function CardapioPanel({ itens, cache, carregando, onCriar, onRemover, onInvalido }: Props) {
  const [nome, setNome] = useState('')
  const [descricao, setDescricao] = useState('')
  const [categoria, setCategoria] = useState<Categoria>('BEBIDA')
  const [preco, setPreco] = useState('')
  const [salvando, setSalvando] = useState(false)

  async function criar() {
    const valor = Number(preco.replace(',', '.'))
    if (!nome.trim() || !(valor > 0)) return onInvalido('Informe o nome e um preço maior que zero para cadastrar o item.')
    setSalvando(true)
    const ok = await onCriar({ nome: nome.trim(), descricao: descricao.trim(), categoria, preco: valor, disponivel: true })
    if (ok) { setNome(''); setDescricao(''); setPreco('') }
    setSalvando(false)
  }

  return (
    <Card titulo="Cardápio" subtitulo={`${itens.length} ${itens.length === 1 ? 'item cadastrado' : 'itens cadastrados'}`}>
      {cache && (
        <Banner tipo="cache" titulo="Dados do cache" texto="O catálogo está temporariamente indisponível. Os itens abaixo podem estar desatualizados." />
      )}

      <View style={st.form}>
        <View style={st.linha}>
          <Field label="Nome" placeholder="Ex.: Espresso duplo…" value={nome} maxLength={80} onChangeText={setNome} />
          <Field label="Preço (R$)" placeholder="0,00" inputMode="decimal" value={preco} onChangeText={setPreco} />
        </View>
        <Field label="Descrição" placeholder="Opcional…" value={descricao} maxLength={300} onChangeText={setDescricao} />
        <View role="radiogroup" aria-label="Categoria" style={st.linha}>
          <Chip label="Bebida" selecionado={categoria === 'BEBIDA'} onPress={() => setCategoria('BEBIDA')} />
          <Chip label="Comida" selecionado={categoria === 'COMIDA'} onPress={() => setCategoria('COMIDA')} />
        </View>
        <Button label="Cadastrar item" carregando={salvando} onPress={() => void criar()} />
      </View>

      {carregando && itens.length === 0 ? (
        <Skeleton />
      ) : itens.length === 0 ? (
        <Text style={st.vazio}>Nenhum item ainda. Cadastre o primeiro acima.</Text>
      ) : (
        <View role="list">
          {itens.map((i) => (
            <View key={i.id} role="listitem" style={st.item}>
              <View style={st.info}>
                <Text style={st.nome} numberOfLines={2}>{i.nome}</Text>
                <View style={st.badges}>
                  <Badge label={i.categoria === 'BEBIDA' ? 'Bebida' : 'Comida'} tom="acao" />
                  <Badge label={i.disponivel ? 'Disponível' : 'Indisponível'} tom={i.disponivel ? 'ok' : 'aviso'} />
                </View>
              </View>
              <View style={st.acoes}>
                <Text style={st.preco}>{brl(i.preco)}</Text>
                <BotaoExcluir alvo={i.nome} onConfirmar={() => onRemover(i.id)} />
              </View>
            </View>
          ))}
        </View>
      )}
    </Card>
  )
}

const st = StyleSheet.create({
  form: { gap: 12 },
  linha: { flexDirection: 'row', flexWrap: 'wrap', gap: 12 },
  vazio: { fontFamily: fonte.corpo, fontSize: 15, color: cor.suave, paddingVertical: 8 },
  item: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 12, paddingVertical: 12, borderTopWidth: 1, borderTopColor: cor.borda },
  info: { flex: 1, minWidth: 0, gap: 6 },
  badges: { flexDirection: 'row', gap: 6, flexWrap: 'wrap' },
  nome: { fontFamily: fonte.corpo, fontSize: 16, fontWeight: '600', color: cor.tinta },
  acoes: { alignItems: 'flex-end', gap: 8 },
  preco: { fontFamily: fonte.corpo, fontSize: 16, fontWeight: '700', color: cor.tinta, fontVariant: ['tabular-nums'] },
})
