import request from '@/utils/request'

// 缓存的公钥
let cachedPublicKey = null

/**
 * 获取RSA公钥
 * @returns {Promise<string>} Base64编码的公钥
 */
export async function getPublicKey() {
  if (cachedPublicKey) {
    return cachedPublicKey
  }
  
  try {
    const response = await request({
      url: '/api/key/public',
      method: 'get'
    })
    
    if (response.code === 200) {
      cachedPublicKey = response.data
      return cachedPublicKey
    }
    throw new Error('获取公钥失败')
  } catch (error) {
    console.error('获取RSA公钥失败:', error)
    throw error
  }
}

/**
 * 使用RSA公钥加密数据
 * @param {string} data 要加密的数据
 * @returns {Promise<string>} Base64编码的加密数据
 */
export async function encryptWithRSA(data) {
  try {
    const publicKey = await getPublicKey()
    
    // 使用JSEncrypt进行RSA加密
    const JSEncrypt = window.JSEncrypt
    if (!JSEncrypt) {
      console.warn('JSEncrypt未加载，返回原始数据')
      return data
    }
    
    const encrypt = new JSEncrypt()
    encrypt.setPublicKey(publicKey)
    const encrypted = encrypt.encrypt(data)
    
    if (!encrypted) {
      console.warn('RSA加密失败，返回原始数据')
      return data
    }
    
    return encrypted
  } catch (error) {
    console.error('RSA加密失败:', error)
    // 加密失败时返回原始数据（兼容模式）
    return data
  }
}

/**
 * 加密密码（用于登录、注册、重置密码）
 * @param {string} password 明文密码
 * @returns {Promise<string>} 加密后的密码
 */
export async function encryptPassword(password) {
  return encryptWithRSA(password)
}
