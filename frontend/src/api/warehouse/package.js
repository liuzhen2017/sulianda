import request from '@/utils/request'

// 查询包裹列表(仓库端)
export function listPackage(query) {
  return request({
    url: '/warehouse/package/list',
    method: 'get',
    params: query
  })
}

// 查询我的包裹列表(客户端，后端强制只返回当前客户的)
export function listMyPackage(query) {
  return request({
    url: '/warehouse/package/my/list',
    method: 'get',
    params: query
  })
}

// 查询包裹详细(仓库端)
export function getPackage(id) {
  return request({
    url: '/warehouse/package/' + id,
    method: 'get'
  })
}

// 查询我的包裹详细(客户端)
export function getMyPackage(id) {
  return request({
    url: '/warehouse/package/my/' + id,
    method: 'get'
  })
}

// 扫码入库
export function scanPackage(data) {
  return request({
    url: '/warehouse/package/scan',
    method: 'post',
    data: data
  })
}

// 修改包裹(快递公司、备注、所属客户)
export function updatePackage(data) {
  return request({
    url: '/warehouse/package',
    method: 'put',
    data: data
  })
}

// 保存包裹照片
export function updatePackagePhotos(id, photos) {
  return request({
    url: '/warehouse/package/' + id + '/photos',
    method: 'put',
    data: { photos: photos }
  })
}

// 勾选多个包裹合并成一箱(箱号自动生成)
export function packPackages(data) {
  return request({
    url: '/warehouse/package/pack',
    method: 'post',
    data: data
  })
}

// 把包裹加入已有且未出库的箱
export function addToBox(data) {
  return request({
    url: '/warehouse/package/addToBox',
    method: 'post',
    data: data
  })
}

// 把包裹移出箱
export function removeFromBox(ids) {
  return request({
    url: '/warehouse/package/removeFromBox',
    method: 'post',
    data: { ids: ids }
  })
}

// 可选客户列表
export function customerOptions() {
  return request({
    url: '/warehouse/package/customerOptions',
    method: 'get'
  })
}

// 删除包裹(仅已入库未装箱)
export function delPackage(ids) {
  return request({
    url: '/warehouse/package/' + ids,
    method: 'delete'
  })
}
