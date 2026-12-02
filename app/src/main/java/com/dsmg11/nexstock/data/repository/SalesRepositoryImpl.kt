package com.dsmg11.nexstock.data.repository

import com.dsmg11.nexstock.domain.model.SaleRecord
import com.dsmg11.nexstock.domain.repository.SalesRepository
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Transaction
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

// MOV-78: salidas de mercadería en la colección "salidas" de Firestore
class SalesRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : SalesRepository {

    private val collection get() = firestore.collection(SALES)

    private fun sinceQuery(since: Long) = collection
        .whereGreaterThanOrEqualTo("soldAt", since)
        .orderBy("soldAt", Query.Direction.DESCENDING)

    override fun observeSalesSince(since: Long): Flow<List<SaleRecord>> = callbackFlow {
        val registration = sinceQuery(since).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot?.documents.orEmpty().mapNotNull { doc ->
                doc.toObject(SaleRecord::class.java)?.copy(id = doc.id)
            })
        }
        awaitClose { registration.remove() }
    }

    override suspend fun getSalesSince(since: Long): Result<List<SaleRecord>> = try {
        val snapshot = sinceQuery(since).get().await()
        Result.success(snapshot.documents.mapNotNull { doc ->
            doc.toObject(SaleRecord::class.java)?.copy(id = doc.id)
        })
    } catch (e: Exception) {
        Result.failure(IllegalStateException("No se pudo leer el historial de ventas", e))
    }

    // Una sola transacción: verifica el stock, crea la salida y descuenta el stock.
    // Así dos celulares vendiendo a la vez nunca dejan el stock en negativo.
    override suspend fun registerSale(sale: SaleRecord): Result<Unit> = try {
        val saleRef = collection.document()
        val productRef = firestore.collection(PRODUCTS).document(sale.productCode)
        val rejection: String? = firestore.runTransaction(Transaction.Function<String?> { tx ->
            val productSnap = tx.get(productRef)
            if (!productSnap.exists()) return@Function "El producto ${sale.productCode} ya no existe"
            val stock = productSnap.getLong("stock") ?: 0L
            if (stock < sale.quantity) {
                return@Function "Stock insuficiente: hay $stock ${sale.unit} de ${sale.productName}"
            }
            tx.set(saleRef, sale.copy(id = saleRef.id))
            tx.update(productRef, "stock", FieldValue.increment(-sale.quantity.toLong()))
            null
        }).await()

        if (rejection != null) Result.failure(IllegalStateException(rejection))
        else Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(IllegalStateException("No se pudo registrar la salida. Revisa tu conexión", e))
    }

    override suspend fun hasDemoSales(): Boolean = try {
        !collection.whereEqualTo("seed", true).limit(1).get().await().isEmpty
    } catch (e: Exception) {
        false
    }

    // Se guardan por lotes (Firestore admite hasta 500 escrituras por lote)
    override suspend fun saveDemoSales(sales: List<SaleRecord>): Result<Int> = try {
        sales.chunked(BATCH_SIZE).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { sale ->
                val ref = collection.document()
                batch.set(ref, sale.copy(id = ref.id))
            }
            batch.commit().await()
        }
        Result.success(sales.size)
    } catch (e: Exception) {
        Result.failure(IllegalStateException("No se pudieron guardar los datos de demostración", e))
    }

    private companion object {
        const val SALES = "salidas"
        const val PRODUCTS = "products"
        const val BATCH_SIZE = 400
    }
}
