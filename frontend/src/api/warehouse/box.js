import request from '@/utils/request'

// 查询箱列表
export function listBox(query) {
  return request({
    url: '/warehouse/box/list',
    method: 'get',
    params: query
  })
}

// 查询箱详细(含箱内包裹)
export function getBox(id) {
  return request({
    url: '/warehouse/box/' + id,
    method: 'get'
  })
}

// 修改箱(箱号、分类/线路、国外单号、重量尺寸、备注)
export function updateBox(data) {
  return request({
    url: '/warehouse/box',
    method: 'put',
    data: data
  })
}

// 箱出库(箱内包裹同步已出库)
export function outboundBox(ids) {
  return request({
    url: '/warehouse/box/outbound',
    method: 'put',
    data: { ids: ids }
  })
}

// 撤销出库
export function revertBox(ids) {
  return request({
    url: '/warehouse/box/revert',
    method: 'put',
    data: { ids: ids }
  })
}

// 删除箱(仅未出库，箱内包裹回到已入库)
export function delBox(ids) {
  return request({
    url: '/warehouse/box/' + ids,
    method: 'delete'
  })
}
