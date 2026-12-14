// Only the local reviewer can decrypt the raw recording. No private key in CI.
import {randomBytes,createCipheriv,publicEncrypt} from 'node:crypto'
import {readFileSync,writeFileSync} from 'node:fs'
const key=randomBytes(32), nonce=randomBytes(12)
const cipher=createCipheriv('aes-256-gcm',key,nonce)
const bytes=Buffer.concat([cipher.update(readFileSync('demo.mp4')),cipher.final()])
const sealed=publicEncrypt({key:readFileSync('recording.pub'),oaepHash:'sha256'},key)
writeFileSync('evidence/demo.enc',Buffer.concat([sealed,nonce,cipher.getAuthTag(),bytes]))
